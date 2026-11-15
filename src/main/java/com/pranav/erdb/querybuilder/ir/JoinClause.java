package com.pranav.erdb.querybuilder.ir;

/**
 * {@code <type> JOIN table ON left = right}
 */
public record JoinClause(JoinType type, TableRef table, ColumnRef left, ColumnRef right) {
}
