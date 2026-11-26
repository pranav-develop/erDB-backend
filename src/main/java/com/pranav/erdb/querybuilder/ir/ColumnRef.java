package com.pranav.erdb.querybuilder.ir;

/**
 * @param schema schema of the column's table, unquoted
 * @param table  table name, unquoted
 * @param alias  the table's alias in the query, unquoted; when set, the column is qualified by it alone
 * @param column column name, unquoted
 */
public record ColumnRef(String schema, String table, String alias, String column) {
}
