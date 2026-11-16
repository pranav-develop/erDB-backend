package com.pranav.erdb.connection;

import com.pranav.erdb.entity.enums.SslMode;

/**
 * Everything needed to open a connection, with the password in plain text.
 * Lives only for the duration of one test; never logged or returned.
 */
public record ConnectionDetails(String host, int port, String databaseName, String username, String password,
                                SslMode sslMode) {

    @Override
    public String toString() {
        return "ConnectionDetails[host=" + host + ", port=" + port + ", databaseName=" + databaseName
                + ", username=" + username + ", sslMode=" + sslMode + "]";
    }
}
