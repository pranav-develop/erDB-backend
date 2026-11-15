package com.pranav.erdb.querybuilder.graph.data;

import com.pranav.erdb.querybuilder.ir.ComparisonOperator;

import java.util.Optional;

/**
 * Filter condition operators, matching the frontend's EFilterOperator values.
 */
public enum FilterOperator {
    EQUALS(ComparisonOperator.EQUALS),
    NOT_EQUALS(ComparisonOperator.NOT_EQUALS),
    GREATER_THAN(ComparisonOperator.GREATER_THAN),
    GREATER_THAN_OR_EQUAL(ComparisonOperator.GREATER_THAN_OR_EQUAL),
    LESS_THAN(ComparisonOperator.LESS_THAN),
    LESS_THAN_OR_EQUAL(ComparisonOperator.LESS_THAN_OR_EQUAL),
    CONTAINS(null),
    IS_EMPTY(null),
    IS_NOT_EMPTY(null);

    private final ComparisonOperator comparison;

    FilterOperator(ComparisonOperator comparison) {
        this.comparison = comparison;
    }

    /** The comparison this operator is, if it's a plain comparison */
    public Optional<ComparisonOperator> comparison() {
        return Optional.ofNullable(comparison);
    }

    /** "is empty" and "is not empty" compare against nothing */
    public boolean takesValue() {
        return this != IS_EMPTY && this != IS_NOT_EMPTY;
    }
}
