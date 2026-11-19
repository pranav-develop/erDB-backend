package com.pranav.erdb.connection;

import com.pranav.erdb.entity.enums.DatabaseType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Logs in with the Postgres JDBC driver and runs two read-only checks.
 */
@Slf4j
@Component
public class PostgresConnectionTester implements ConnectionTester {

    private static final int SOCKET_TIMEOUT_SECONDS = 10;
    private static final int MAX_VERSION_LENGTH = 300;

    @Override
    public DatabaseType getSupportedType() {
        return DatabaseType.POSTGRES;
    }

    @Override
    public ConnectionTestResult test(ConnectionDetails details) {
        long start = System.nanoTime();
        try (Connection connection = PostgresConnections.open(details, SOCKET_TIMEOUT_SECONDS);
             Statement statement = connection.createStatement()) {
            String version = queryOne(statement, "select version()");
            // Generated SQL escapes string literals the standard way, which needs this setting on
            if (!"on".equalsIgnoreCase(queryOne(statement, "show standard_conforming_strings"))) {
                return ConnectionTestResult.failed(
                        "Connected, but standard_conforming_strings is off; erDB needs it on", elapsedMs(start));
            }
            return new ConnectionTestResult(true, "Connected", truncate(version), elapsedMs(start));
        } catch (SQLException e) {
            log.info("Connection test to {}:{} failed: {} ({})", details.host(), details.port(), e.getMessage(),
                    e.getSQLState());
            return ConnectionTestResult.failed(PostgresConnections.describe(e, details), elapsedMs(start));
        }
    }

    private static String queryOne(Statement statement, String sql) throws SQLException {
        try (ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getString(1) : null;
        }
    }

    private static String truncate(String value) {
        return value == null || value.length() <= MAX_VERSION_LENGTH ? value : value.substring(0, MAX_VERSION_LENGTH);
    }

    private static long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
