package com.javiermediavillavegas.todoapp.e2e;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * Empties every table of the test database before each end-to-end test (TESTING.md, TEST DESIGN), except Flyway's
 * schema history: end-to-end tests cannot roll back, so this is how each one starts from a known state.
 */
public class DatabaseCleanupExtension implements BeforeEachCallback {

    private static final String SCHEMA_HISTORY = "flyway_schema_history";

    @Override
    public void beforeEach(ExtensionContext context) throws SQLException {
        DataSource dataSource = SpringExtension.getApplicationContext(context).getBean(DataSource.class);
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            List<String> tables = tablesToEmpty(statement);
            // TRUNCATE refuses tables referenced by foreign keys while the checks are on.
            statement.execute("SET FOREIGN_KEY_CHECKS = 0");
            try {
                for (String table : tables) {
                    statement.execute("TRUNCATE TABLE `" + table + "`");
                }
            } finally {
                statement.execute("SET FOREIGN_KEY_CHECKS = 1");
            }
        }
    }

    private static List<String> tablesToEmpty(Statement statement) throws SQLException {
        List<String> tables = new ArrayList<>();
        try (ResultSet result = statement.executeQuery("""
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'""")) {
            while (result.next()) {
                String table = result.getString(1);
                if (!table.equalsIgnoreCase(SCHEMA_HISTORY)) {
                    tables.add(table);
                }
            }
        }
        return tables;
    }
}
