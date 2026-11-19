package com.pranav.erdb.sync;

/**
 * How one column differs between a table and the erDB entity with its name.
 *
 * @param databaseValue the column in the database, e.g. "integer, not null, primary key"; null if only in erDB
 * @param erdbValue     the column in erDB, in the same form; null if only in the database
 */
public record ColumnDifference(String column, String databaseValue, String erdbValue) {
}
