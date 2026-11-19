package com.pranav.erdb.errors;

/**
 * A user's connected database couldn't be read. The message is safe to show and says what went wrong.
 */
public class RemoteDatabaseException extends RuntimeException {
    public RemoteDatabaseException(String message) {
        super(message);
    }
}
