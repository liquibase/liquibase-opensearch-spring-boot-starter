package liquibase.ext.opensearch.integration.spring;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.Map;

/**
 * @param enabled                    Defines whether the liquibase OpenSearch integration is enabled. Has no impact on other liquibase or OpenSearch integrations.
 * @param changelogFile              Path to the liquibase changelog file (must be on the classpath).
 * @param contexts                   Context filter to be used.
 * @param parameters                 Change log parameters.
 * @param labelFilterArgs            Label filter to be used.
 * @param tag                        Tag up to which (inclusive) the changelog is applied. If not set, the whole changelog is applied.
 * @param clearChecksums             Whether to clear all checksums stored in the liquibase changelog index before the update, so that they are recalculated.
 * @param databaseChangeLogIndex     Name of the OpenSearch index in which the liquibase changelog is stored
 * @param databaseChangeLogLockIndex Name of the OpenSearch index in which the liquibase changelog lock is stored
 */
@ConfigurationProperties("opensearch.liquibase")
public record SpringLiquibaseOpenSearchProperties(
        @DefaultValue("true")
        boolean enabled,

        @DefaultValue("db/changelog/db.changelog-master.yaml")
        String changelogFile,

        String contexts,

        Map<String, String> parameters,

        String labelFilterArgs,

        String tag,

        @DefaultValue("false")
        boolean clearChecksums,

        @DefaultValue("databasechangelog")
        String databaseChangeLogIndex,

        @DefaultValue("databasechangeloglock")
        String databaseChangeLogLockIndex
) {
}
