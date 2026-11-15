package com.pranav.erdb.querybuilder.ir;

/**
 * @param table  table name, unquoted
 * @param column column name, unquoted
 */
public record ColumnRef(String table, String column) {
}
