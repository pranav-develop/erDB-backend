package com.pranav.erdb.querybuilder.ir;

/**
 * @param name table name, unquoted; the dialect quotes it
 */
public record TableRef(String name) {
}
