package com.pranav.erdb.querybuilder.dialect;

/**
 * Database dialect a stored query is written for.
 */
public enum QueryDialect {
    POSTGRES,
    /** SQL written by the user in a QUERY diagram, stored exactly as written */
    RAW
}
