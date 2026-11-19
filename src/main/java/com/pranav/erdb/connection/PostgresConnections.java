package com.pranav.erdb.connection;

import com.pranav.erdb.entity.enums.SslMode;

import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens read-only connections to a user's Postgres database, shared by the connection tester
 * and the schema reader.
 * <p>
 * Only the host, port and database name go in the URL (the database name URL-encoded, the host
 * already restricted to hostname/IP characters by the validator), so user input can't add driver
 * parameters such as socketFactory; everything else is passed as Properties.
 */
final class PostgresConnections {

    private static final String CONNECT_TIMEOUT_SECONDS = "5";
    private static final String LOGIN_TIMEOUT_SECONDS = "5";

    private PostgresConnections() {
    }

    /**
     * @param socketTimeoutSeconds how long one query may go without a reply before it's abandoned
     */
    static Connection open(ConnectionDetails details, int socketTimeoutSeconds) throws SQLException {
        return DriverManager.getConnection(url(details), properties(details, socketTimeoutSeconds));
    }

    static String url(ConnectionDetails details) {
        String host = details.host().contains(":") ? "[" + details.host() + "]" : details.host();
        return "jdbc:postgresql://" + host + ":" + details.port() + "/"
                + URLEncoder.encode(details.databaseName(), StandardCharsets.UTF_8);
    }

    static Properties properties(ConnectionDetails details, int socketTimeoutSeconds) {
        Properties properties = new Properties();
        properties.setProperty("user", details.username());
        properties.setProperty("password", details.password());
        properties.setProperty("connectTimeout", CONNECT_TIMEOUT_SECONDS);
        properties.setProperty("loginTimeout", LOGIN_TIMEOUT_SECONDS);
        properties.setProperty("socketTimeout", String.valueOf(socketTimeoutSeconds));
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
    static String describe(SQLException e, ConnectionDetails details) {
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
}
