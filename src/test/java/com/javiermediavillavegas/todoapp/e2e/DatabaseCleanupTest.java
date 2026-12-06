package com.javiermediavillavegas.todoapp.e2e;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves end-to-end tests start with empty tables (TESTING.md, TEST DESIGN). The same test runs twice; each run checks
 * the table is empty and then writes a row that, unlike in database tests, is committed and stays. Whichever run goes
 * second would find the other's row if the cleanup had not emptied the table, so the check does not depend on the
 * order the runs go in.
 */
@EndToEndTest
class DatabaseCleanupTest {

    @Autowired
    private JdbcTemplate jdbc;

    @RepeatedTest(2)
    void eachTestStartsWithEmptyTables() {
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM smoke_entity", Long.class)).isZero();

        jdbc.update("INSERT INTO smoke_entity (name) VALUES ('committed by this test')");

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM smoke_entity", Long.class)).isEqualTo(1);
    }

    @Test
    void keepsTheSchemaHistory() {
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM flyway_schema_history", Long.class)).isPositive();
    }
}
