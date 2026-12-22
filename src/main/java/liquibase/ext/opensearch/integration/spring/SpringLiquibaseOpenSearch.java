package liquibase.ext.opensearch.integration.spring;

import liquibase.Scope;
import liquibase.UpdateSummaryOutputEnum;
import liquibase.analytics.configuration.AnalyticsArgs;
import liquibase.changelog.ChangeLogParameters;
import liquibase.command.CommandScope;
import liquibase.command.core.ClearChecksumsCommandStep;
import liquibase.command.core.UpdateCommandStep;
import liquibase.command.core.UpdateToTagCommandStep;
import liquibase.command.core.helpers.DatabaseChangelogCommandStep;
import liquibase.command.core.helpers.DbUrlConnectionArgumentsCommandStep;
import liquibase.command.core.helpers.ShowSummaryArgument;
import liquibase.exception.CommandExecutionException;
import liquibase.ext.opensearch.database.OpenSearchConnection;
import liquibase.ext.opensearch.database.OpenSearchLiquibaseDatabase;
import liquibase.integration.IntegrationDetails;
import liquibase.logging.Logger;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.util.StringUtils;

import java.util.HashMap;

/**
 * A Spring wrapper around liquibase-opensearch.
 *
 * <p>
 * This automatically executes the changelog using the provided OpenSearch client.
 * Use this with Spring Boot and the provided {@link LiquibaseOpenSearchAutoConfiguration}.
 * </p>
 */
public class SpringLiquibaseOpenSearch implements InitializingBean {

    protected final Logger log = Scope.getCurrentScope().getLog(SpringLiquibaseOpenSearch.class);

    private final OpenSearchClient openSearchClient;

    private final SpringLiquibaseOpenSearchProperties properties;
    private final SharedLiquibaseProperties liquibaseProperties;

    public SpringLiquibaseOpenSearch(final OpenSearchClient openSearchClient, final SpringLiquibaseOpenSearchProperties properties, final SharedLiquibaseProperties liquibaseProperties) {
        this.openSearchClient = openSearchClient;
        this.properties = properties;
        this.liquibaseProperties = liquibaseProperties;
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        if (!properties.enabled()) {
            log.info("liquibase-opensearch did not run because it is disabled via configuration (opensearch.liquibase.enabled)");
            return;
        }

        final var scopeVars = new HashMap<String, Object>();
        scopeVars.put(Scope.Attr.ui.name(), this.liquibaseProperties.uiService().getUiServiceClass().getDeclaredConstructor().newInstance());
        scopeVars.put(Scope.Attr.integrationDetails.name(), new IntegrationDetails("liquibase-opensearch-spring-boot-starter"));

        if (this.liquibaseProperties.analyticsEnabled() != null) {
            scopeVars.put(AnalyticsArgs.ENABLED.getKey(), this.liquibaseProperties.analyticsEnabled());
        }
        scopeVars.put(Scope.Attr.maxAnalyticsCacheSize.name(), 10);

        if (this.liquibaseProperties.licenseKey() != null) {
            log.fine("Using PRO licenseKey.");
            scopeVars.put("liquibase.licenseKey", this.liquibaseProperties.licenseKey());
        }

        Scope.child(scopeVars,
                () -> {
                    // we want to re-use the connection which spring-data-opensearch (or somebody else) already constructed
                    // => do not rely on liquibase' standard mechanism of constructing a new connection, instead we pass our own database.
                    final var connection = new OpenSearchConnection(openSearchClient);
                    final var database = new OpenSearchLiquibaseDatabase();
                    database.setConnection(connection);
                    database.setDatabaseChangeLogTableName(this.properties.databaseChangeLogIndex());
                    database.setDatabaseChangeLogLockTableName(this.properties.databaseChangeLogLockIndex());
                    try {
                        final var changeLogParameters = new ChangeLogParameters(database);
                        if (properties.parameters() != null) {
                            properties.parameters().forEach(changeLogParameters::set);
                        }

                        if (properties.clearChecksums()) {
                            new CommandScope(ClearChecksumsCommandStep.COMMAND_NAME)
                                    .addArgumentValue(DbUrlConnectionArgumentsCommandStep.DATABASE_ARG, database)
                                    .execute();
                        }

                        createUpdateCommand()
                                .addArgumentValue(ShowSummaryArgument.SHOW_SUMMARY_OUTPUT, UpdateSummaryOutputEnum.LOG)
                                .addArgumentValue(DbUrlConnectionArgumentsCommandStep.DATABASE_ARG, database)
                                .addArgumentValue(DatabaseChangelogCommandStep.CHANGELOG_PARAMETERS, changeLogParameters)
                                .execute();
                    } finally {
                        // also closes the connection, but not the OpenSearch client (which is not owned by it)
                        database.close();
                    }
                });
    }

    private CommandScope createUpdateCommand() throws CommandExecutionException {
        if (StringUtils.hasText(properties.tag())) {
            return new CommandScope(UpdateToTagCommandStep.COMMAND_NAME)
                    .addArgumentValue(UpdateToTagCommandStep.TAG_ARG, properties.tag())
                    .addArgumentValue(UpdateToTagCommandStep.CHANGELOG_FILE_ARG, properties.changelogFile())
                    .addArgumentValue(UpdateToTagCommandStep.CONTEXTS_ARG, properties.contexts())
                    .addArgumentValue(UpdateToTagCommandStep.LABEL_FILTER_ARG, properties.labelFilterArgs());
        }
        return new CommandScope(UpdateCommandStep.COMMAND_NAME)
                .addArgumentValue(UpdateCommandStep.CHANGELOG_FILE_ARG, properties.changelogFile())
                .addArgumentValue(UpdateCommandStep.CONTEXTS_ARG, properties.contexts())
                .addArgumentValue(UpdateCommandStep.LABEL_FILTER_ARG, properties.labelFilterArgs());
    }

}
