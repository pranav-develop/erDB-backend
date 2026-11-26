package com.pranav.erdb.querybuilder.ir;

/**
 * @param schema schema name, unquoted
 * @param name   table name, unquoted; the dialect quotes both
 * @param alias  name the query refers to the table by, unquoted; null = none
 */
public record TableRef(String schema, String name, String alias) {
}
