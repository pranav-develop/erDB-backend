package com.pranav.erdb.connection;

import com.pranav.erdb.entity.enums.DatabaseType;

/**
 * Checks that erDB can log in to a database of one type. Implementations open a fresh
 * connection per test (no pooling) and never include the password in a result or log.
 */
public interface ConnectionTester {

    DatabaseType getSupportedType();

    ConnectionTestResult test(ConnectionDetails details);
}
