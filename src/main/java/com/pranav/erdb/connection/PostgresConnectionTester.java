package com.pranav.erdb.connection;

import com.pranav.erdb.entity.enums.DatabaseType;
import com.pranav.erdb.entity.enums.SslMode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Logs in with the Postgres JDBC driver and runs two read-only checks.
 * <p>
 * Only the host, port and database name go in the URL (the database name URL-encoded, the host
 * already restricted to hostname/IP characters by the validator), so user input can't add driver
 * parameters such as socketFactory; everything else is passed as Properties.
 */
@Slf4j
@Component
public class PostgresConnectionTester implements ConnectionTester {

    private static final String CONNECT_TIMEOUT_SECONDS = "5";
    private static final String LOGIN_TIMEOUT_SECONDS = "5";
    private static final String SOCKET_TIMEOUT_SECONDS = "10";
    private static final int MAX_VERSION_LENGTH = 300;

    @Override
    public DatabaseType getSupportedType() {
        return DatabaseType.POSTGRES;
    }

    @Override
    public ConnectionTestResult test(ConnectionDetails details) {
        long start = System.nanoTime();
        try (Connection connection = DriverManager.getConnection(url(details), properties(details));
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
            return ConnectionTestResult.failed(describe(e, details), elapsedMs(start));
        }
    }

    String url(ConnectionDetails details) {
        String host = details.host().contains(":") ? "[" + details.host() + "]" : details.host();
        return "jdbc:postgresql://" + host + ":" + details.port() + "/"
                + URLEncoder.encode(details.databaseName(), StandardCharsets.UTF_8);
    }

    Properties properties(ConnectionDetails details) {
        Properties properties = new Properties();
        properties.setProperty("user", details.username());
        properties.setProperty("password", details.password());
        properties.setProperty("connectTimeout", CONNECT_TIMEOUT_SECONDS);
        properties.setProperty("loginTimeout", LOGIN_TIMEOUT_SECONDS);
        properties.setProperty("socketTimeout", SOCKET_TIMEOUT_SECONDS);
        properties.setProperty("readOnly", "true");
        properties.setProperty("ApplicationName", "erDB");
        switch (details.sslMode()) {
            case DISABLE -> properties.setProperty("sslmode", "disable");
            case REQUIRE -> properties.setProperty("sslmode", "require");
            case VERIFY_FULL -> {
                properties.setProperty("sslmode", "verify-full");
                // Check the certificate against the JVM's trusted CAs, not a file in the server's home
                properties.setProperty("sslfactory", "org.postgresql.ssl.DefaultJavaSSLFactory");
            }
        }
        return properties;
    }

    /**
     * A message the user can act on. Driver messages can echo connection details, so they're
     * only logged; the password itself is never part of one.
     */
    String describe(SQLException e, ConnectionDetails details) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        String message = e.getMessage() == null ? "" : e.getMessage();
        String target = details.host() + ":" + details.port();

        if ("28P01".equals(state)) {
            return "Wrong username or password";
        }
        if ("28000".equals(state)) {
            return message.contains("no encryption")
                    ? "The server requires SSL; choose Require or Verify full"
                    : "The server refused this login for user " + details.username();
        }
        if ("3D000".equals(state)) {
            return "Database \"" + details.databaseName() + "\" doesn't exist";
        }
        if (message.contains("does not support SSL")) {
            return "The server doesn't support SSL; choose Disable if this network is trusted";
        }
        if (details.sslMode() == SslMode.VERIFY_FULL && hasCause(e, javax.net.ssl.SSLException.class)) {
            return "The server's SSL certificate couldn't be verified";
        }
        if (hasCause(e, UnknownHostException.class)) {
            return "Couldn't find host " + details.host();
        }
        if (hasCause(e, SocketTimeoutException.class)) {
            return "Timed out reaching " + target;
        }
        if (hasCause(e, ConnectException.class) || hasCause(e, NoRouteToHostException.class)
                || state.startsWith("08")) {
            return "Couldn't reach " + target;
        }
        return "Couldn't connect to " + target;
    }

    private static boolean hasCause(Throwable error, Class<? extends Throwable> type) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (type.isInstance(cause)) {
                return true;
            }
        }
        return false;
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
