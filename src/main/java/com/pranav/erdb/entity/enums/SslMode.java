package com.pranav.erdb.entity.enums;

/**
 * How a connection uses SSL.
 */
public enum SslMode {
    /** No SSL; only for local or trusted networks */
    DISABLE,
    /** Encrypted, without checking the server's certificate */
    REQUIRE,
    /** Encrypted, and the server's certificate and hostname are checked */
    VERIFY_FULL
}
