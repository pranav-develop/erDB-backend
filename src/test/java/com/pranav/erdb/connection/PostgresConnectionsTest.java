package com.pranav.erdb.connection;

import com.pranav.erdb.entity.enums.SslMode;
import org.junit.jupiter.api.Test;

import java.net.ConnectException;
import java.net.UnknownHostException;
import java.sql.SQLException;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class PostgresConnectionsTest {

    private final ConnectionDetails details =
            new ConnectionDetails("db.example.com", 5432, "app", "reader", "hunter2", SslMode.REQUIRE);

    @Test
    void databaseNameIsEncodedSoItCannotAddUrlParameters() {
        ConnectionDetails sneaky = new ConnectionDetails("db.example.com", 5432,
                "app?socketFactory=evil.Factory&x=", "reader", "pw", SslMode.DISABLE);

        String url = PostgresConnections.url(sneaky);

        assertEquals("jdbc:postgresql://db.example.com:5432/app%3FsocketFactory%3Devil.Factory%26x%3D", url);
    }

    @Test
    void ipv6HostsAreBracketed() {
        ConnectionDetails ipv6 = new ConnectionDetails("2001:db8::1", 5432, "app", "u", "p", SslMode.DISABLE);

        assertEquals("jdbc:postgresql://[2001:db8::1]:5432/app", PostgresConnections.url(ipv6));
    }

    @Test
    void verifyFullChecksTheCertificateWithTheJvmTrustStore() {
        Properties properties = PostgresConnections.properties(
                new ConnectionDetails("h", 5432, "d", "u", "p", SslMode.VERIFY_FULL), 10);

        assertEquals("verify-full", properties.getProperty("sslmode"));
        assertEquals("org.postgresql.ssl.DefaultJavaSSLFactory", properties.getProperty("sslfactory"));
        assertEquals("true", properties.getProperty("readOnly"));
    }

    @Test
    void errorsAreDescribedWithoutThePassword() {
        assertEquals("Wrong username or password",
                PostgresConnections.describe(new SQLException("password authentication failed", "28P01"), details));
        assertEquals("Database \"app\" doesn't exist",
                PostgresConnections.describe(new SQLException("database \"app\" does not exist", "3D000"), details));
        assertEquals("The server requires SSL; choose Require or Verify full",
                PostgresConnections.describe(new SQLException("no pg_hba.conf entry for host, no encryption", "28000"), details));
        assertEquals("The server doesn't support SSL; choose Disable if this network is trusted",
                PostgresConnections.describe(new SQLException("The server does not support SSL.", "08004"), details));
        assertEquals("Couldn't reach db.example.com:5432",
                PostgresConnections.describe(new SQLException("Connection refused", "08001", new ConnectException()), details));
        assertEquals("Couldn't find host db.example.com",
                PostgresConnections.describe(new SQLException("x", "08001", new UnknownHostException()), details));
        assertEquals("Couldn't connect to db.example.com:5432",
                PostgresConnections.describe(new SQLException("something else", "XX000"), details));
    }

    @Test
    void detailsNeverPrintThePassword() {
        assertFalse(details.toString().contains("hunter2"));
    }
}
