package com.pranav.erdb.dto.database;

/**
 * Where a database's connection stands: no details yet, saved but not tested since,
 * or the result of the latest test of the saved details.
 */
public enum ConnectionStatus {
    NOT_SET,
    UNTESTED,
    CONNECTED,
    FAILED;

    public static ConnectionStatus of(boolean hasConnection, Boolean lastTestOk) {
        if (!hasConnection) {
            return NOT_SET;
        }
        if (lastTestOk == null) {
            return UNTESTED;
        }
        return lastTestOk ? CONNECTED : FAILED;
    }
}
