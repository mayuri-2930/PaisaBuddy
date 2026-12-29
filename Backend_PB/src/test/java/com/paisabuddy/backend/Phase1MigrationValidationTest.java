package com.paisabuddy.backend;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {"debug=false", "logging.level.root=ERROR", "spring.jpa.show-sql=false"})
@ActiveProfiles("test")
class Phase1MigrationValidationTest {

    @Autowired private Flyway flyway;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void flywayV2AddsBudgetAndGoalSchemaWithoutChangingLegacyMoneyPrecision() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("2");
        Integer amountScale = jdbcTemplate.queryForObject(
                "SELECT NUMERIC_SCALE FROM INFORMATION_SCHEMA.COLUMNS "
                        + "WHERE TABLE_NAME = 'TRANSACTIONS' AND COLUMN_NAME = 'AMOUNT'",
                Integer.class);
        assertThat(amountScale).isEqualTo(2);
        Integer paymentLinkColumn = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS "
                        + "WHERE TABLE_NAME = 'RESERVED' AND COLUMN_NAME = 'PAYMENT_TRANSACTION_ID'",
                Integer.class);
        assertThat(paymentLinkColumn).isEqualTo(1);
        Integer budgetTable = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME = 'BUDGETS'", Integer.class);
        assertThat(budgetTable).isEqualTo(1);
        Integer goalDescriptionColumn = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS "
                        + "WHERE TABLE_NAME = 'GOALS' AND COLUMN_NAME = 'DESCRIPTION'",
                Integer.class);
        assertThat(goalDescriptionColumn).isEqualTo(1);
    }
}
