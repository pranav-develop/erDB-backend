package com.pranav.erdb.connection;

/**
 * Reading a connected database's structure failed. The message is safe to show the user.
 */
public class SchemaReadException extends Exception {
    public SchemaReadException(String message) {
        super(message);
    }
}
