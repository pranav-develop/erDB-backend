package com.pranav.erdb.querybuilder.ir;

/**
 * A column of the query's result.
 */
public sealed interface SelectItem {

    record Column(ColumnRef column) implements SelectItem {
    }

    /**
     * @param alias result column name; null = let the database name it
     */
    record Aggregate(AggregateFunction function, ColumnRef column, String alias) implements SelectItem {
    }
}
