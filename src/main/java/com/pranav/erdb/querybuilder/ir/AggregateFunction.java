package com.pranav.erdb.querybuilder.ir;

public enum AggregateFunction {
    COUNT,
    SUM,
    AVG,
    MIN,
    MAX;

    /** Functions that only make sense on numbers */
    public boolean requiresNumber() {
        return this == SUM || this == AVG;
    }
}
