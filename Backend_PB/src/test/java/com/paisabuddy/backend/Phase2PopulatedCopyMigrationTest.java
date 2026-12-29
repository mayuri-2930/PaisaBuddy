package com.paisabuddy.backend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** Optional integrity check for a temporary copy of the recorded Phase 1 database snapshot. */
@EnabledIfSystemProperty(named = "paisabuddy.verify-populated-copy", matches = "true")
@SpringBootTest(properties = {"debug=false", "logging.level.root=ERROR", "spring.jpa.show-sql=false"})
@ActiveProfiles("test")
class Phase2PopulatedCopyMigrationTest {

    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void additiveMigrationsRetainTheSnapshotRowCounts() {
        assertThat(count("USERS")).isEqualTo(7);
        assertThat(count("TRANSACTIONS")).isEqualTo(34);
        assertThat(count("RESERVED")).isEqualTo(39);
        assertThat(count("GOALS")).isEqualTo(5);
        assertThat(count("GOAL_CONTRIBUTION")).isEqualTo(5);
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from RESERVED where PAYMENT_TRANSACTION_ID is not null", Long.class)).isEqualTo(4);
        assertThat(jdbcTemplate.queryForObject("select count(*) from BUDGETS", Long.class)).isZero();
    }

    private long count(String table) {
        return jdbcTemplate.queryForObject("select count(*) from " + table, Long.class);
    }
}
