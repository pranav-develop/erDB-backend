package com.pranav.erdb.connection;

/**
 * A column as read from a connected database.
 *
 * @param dataType the database's own type text, e.g. "character varying(20)"
 * @param position order in the table, starting at 1
 */
public record ColumnInfo(String name, String dataType, boolean nullable, boolean primaryKey, int position) {
}
