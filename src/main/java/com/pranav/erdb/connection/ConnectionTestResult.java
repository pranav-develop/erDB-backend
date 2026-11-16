package com.pranav.erdb.connection;

/**
 * @param message       what happened, safe to show the user
 * @param serverVersion null when the connection failed
 */
public record ConnectionTestResult(boolean ok, String message, String serverVersion, long latencyMs) {

    public static ConnectionTestResult failed(String message, long latencyMs) {
        return new ConnectionTestResult(false, message, null, latencyMs);
    }
}
