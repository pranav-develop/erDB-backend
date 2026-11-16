package com.pranav.erdb.errors;

/**
 * The server is missing configuration a feature needs (e.g. the credentials encryption key).
 * The message is safe to show and says what to set.
 */
public class ConfigurationException extends RuntimeException {
    public ConfigurationException(String message) {
        super(message);
    }
}
