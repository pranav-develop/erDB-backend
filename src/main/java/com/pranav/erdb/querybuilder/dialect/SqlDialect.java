package com.pranav.erdb.querybuilder.dialect;

import com.pranav.erdb.querybuilder.ir.AggregateFunction;
import com.pranav.erdb.querybuilder.ir.JoinType;
import com.pranav.erdb.querybuilder.ir.Literal;

/**
 * Everything that differs between databases when writing SQL. Supporting a new database
 * means implementing this interface as a Spring bean and adding its {@link QueryDialect};
 * validators, converters and the renderer stay unchanged.
 */
public interface SqlDialect {

    QueryDialect id();

    /** Shown in messages, e.g. "Postgres" */
    String displayName();

    /** Longest table, column or alias name the database accepts */
    int maxIdentifierLength();

    /** Identifier in the database's quotes, with embedded quote characters escaped */
    String quoteIdentifier(String identifier);

    /** A value written safely as a literal */
    String literal(Literal literal);

    /**
     * Case-insensitive "column contains text"
     *
     * @param quotedColumn already-quoted column, e.g. "orders"."name"
     */
    String contains(String quotedColumn, String text);

    /** Clause appended after the rest of the query, e.g. "LIMIT 10" */
    String limit(int rows);

    default boolean supports(JoinType joinType) {
        return true;
    }

    default String joinKeyword(JoinType joinType) {
        return switch (joinType) {
            case INNER -> "INNER JOIN";
            case LEFT -> "LEFT JOIN";
            case RIGHT -> "RIGHT JOIN";
            case FULL -> "FULL JOIN";
        };
    }

    default String aggregateFunction(AggregateFunction function) {
        return function.name();
    }
}
