package com.pranav.erdb.connection;

/**
 * A schema of a connected database and how many tables it has.
 */
public record SchemaInfo(String name, int tableCount) {
}
