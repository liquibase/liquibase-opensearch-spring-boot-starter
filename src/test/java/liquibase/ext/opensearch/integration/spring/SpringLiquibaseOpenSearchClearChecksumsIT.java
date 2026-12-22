package liquibase.ext.opensearch.integration.spring;

import liquibase.exception.ValidationFailedException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
    "opensearch.liquibase.database-change-log-index=clearchecksumschangelogindex",
    "opensearch.liquibase.database-change-log-lock-index=clearchecksumschangeloglockindex",
    "opensearch.liquibase.parameters.test-index=clearchecksumstestindex",
})
class SpringLiquibaseOpenSearchClearChecksumsIT extends AbstractOpenSearchIT {

    @Autowired
    private SpringLiquibaseOpenSearchProperties properties;

    @Autowired
    private SharedLiquibaseProperties sharedProperties;

    @Test
    void itAcceptsModifiedChangesetsOnlyIfTheChecksumsAreCleared() {
        // the application context already ran the changelog, but with another value for the parameter
        assertThatThrownBy(() -> runModifiedChangelog(false)).hasRootCauseInstanceOf(ValidationFailedException.class);
        assertThatCode(() -> runModifiedChangelog(true)).doesNotThrowAnyException();
    }

    private void runModifiedChangelog(final boolean clearChecksums) throws Exception {
        final var modifiedProperties = new SpringLiquibaseOpenSearchProperties(
                true,
                this.properties.changelogFile(),
                null,
                Map.of("test-index", "clearchecksumstestindex", "test-value", "modified"),
                null,
                null,
                clearChecksums,
                this.properties.databaseChangeLogIndex(),
                this.properties.databaseChangeLogLockIndex());
        new SpringLiquibaseOpenSearch(this.openSearchClient, modifiedProperties, this.sharedProperties).afterPropertiesSet();
    }

}
