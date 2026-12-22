package liquibase.ext.opensearch.integration.spring;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
    "opensearch.liquibase.changelog-file=liquibase/ext/changelog.tag.yaml",
    "opensearch.liquibase.tag=v1",
    "opensearch.liquibase.database-change-log-index=tagchangelogindex",
    "opensearch.liquibase.database-change-log-lock-index=tagchangeloglockindex",
    "opensearch.liquibase.parameters.test-index=tagtestindex",
})
class SpringLiquibaseOpenSearchTagIT extends AbstractOpenSearchIT {

    @Autowired
    private SpringLiquibaseOpenSearchProperties properties;

    @Autowired
    private SharedLiquibaseProperties sharedProperties;

    @Test
    void itRanTheChangelogOnlyUpToTheTag() {
        assertTrue(indexExists("tagtestindex-before-tag"));
        assertFalse(indexExists("tagtestindex-after-tag"));
    }

    @Test
    void itRunsTheWholeChangelogIfTheTagIsEmpty() throws Exception {
        final var emptyTagProperties = new SpringLiquibaseOpenSearchProperties(
                true,
                this.properties.changelogFile(),
                null,
                Map.of("test-index", "emptytagtestindex"),
                null,
                "",
                false,
                "emptytagchangelogindex",
                "emptytagchangeloglockindex");

        new SpringLiquibaseOpenSearch(this.openSearchClient, emptyTagProperties, this.sharedProperties).afterPropertiesSet();

        assertTrue(indexExists("emptytagtestindex-before-tag"));
        assertTrue(indexExists("emptytagtestindex-after-tag"));
    }

}
