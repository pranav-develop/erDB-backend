package com.pranav.erdb.querybuilder.ir;

import java.util.List;

/**
 * Row condition tree for WHERE.
 */
public sealed interface Condition {

    /** All conditions must hold */
    record And(List<Condition> conditions) implements Condition {
    }

    /** At least one condition must hold */
    record Or(List<Condition> conditions) implements Condition {
    }

    record Comparison(ColumnRef column, ComparisonOperator operator, Literal value) implements Condition {
    }

    /**
     * @param isNull true = "is empty" (no value), false = "is not empty"
     */
    record NullCheck(ColumnRef column, boolean isNull) implements Condition {
    }

    /** Case-insensitive "column contains text"; how it's written depends on the database */
    record Contains(ColumnRef column, String text) implements Condition {
    }

    /** Combines conditions, avoiding a wrapper for a single one */
    static Condition all(List<Condition> conditions) {
        return conditions.size() == 1 ? conditions.get(0) : new And(List.copyOf(conditions));
    }

    static Condition any(List<Condition> conditions) {
        return conditions.size() == 1 ? conditions.get(0) : new Or(List.copyOf(conditions));
    }
}
