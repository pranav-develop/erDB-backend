package com.pranav.erdb.errors;

/**
 * The request can't run in the current state (e.g. a sync is already running). The message is safe to show.
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
