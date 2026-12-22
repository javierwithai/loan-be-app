package com.javiermediavillavegas.loanapp.e2e

import java.sql.Statement
import javax.sql.DataSource
import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext
import org.springframework.test.context.junit.jupiter.SpringExtension

/**
 * Empties every table of the test database before each end-to-end test (TESTING.md, TEST DESIGN), except Flyway's
 * schema history: end-to-end tests cannot roll back, so this is how each one starts from a known state.
 */
class DatabaseCleanupExtension : BeforeEachCallback {

    override fun beforeEach(context: ExtensionContext) {
        val dataSource = SpringExtension.getApplicationContext(context).getBean(DataSource::class.java)
        dataSource.connection.use { connection ->
            connection.createStatement().use { statement ->
                val tables = tablesToEmpty(statement)
                // TRUNCATE refuses tables referenced by foreign keys while the checks are on.
                statement.execute("SET FOREIGN_KEY_CHECKS = 0")
                try {
                    tables.forEach { table -> statement.execute("TRUNCATE TABLE `$table`") }
                    // TRUNCATE sends the counter of the user ids back to 1, and the migration (V6) starts it at 501.
                    statement.execute("ALTER TABLE `user` AUTO_INCREMENT = $FIRST_ASSIGNED_USER_ID")
                } finally {
                    statement.execute("SET FOREIGN_KEY_CHECKS = 1")
                }
            }
        }
    }

    private fun tablesToEmpty(statement: Statement): List<String> {
        val tables = mutableListOf<String>()
        statement.executeQuery(
            """
            SELECT table_name FROM information_schema.tables
            WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'
            """.trimIndent()
        ).use { result ->
            while (result.next()) {
                val table = result.getString(1)
                if (!table.equals(SCHEMA_HISTORY, ignoreCase = true)) {
                    tables.add(table)
                }
            }
        }
        return tables
    }

    private companion object {
        const val SCHEMA_HISTORY = "flyway_schema_history"
        const val FIRST_ASSIGNED_USER_ID = 501
    }
}
