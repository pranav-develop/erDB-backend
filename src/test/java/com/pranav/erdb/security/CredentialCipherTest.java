package com.pranav.erdb.security;

import com.pranav.erdb.errors.ConfigurationException;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class CredentialCipherTest {

    private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
    private final CredentialCipher cipher = new CredentialCipher(KEY);

    @Test
    void roundTrips() {
        String stored = cipher.encrypt("s3cret pässword");

        assertTrue(stored.startsWith("v1:"));
        assertFalse(stored.contains("s3cret"));
        assertEquals("s3cret pässword", cipher.decrypt(stored));
    }

    @Test
    void usesAFreshIvEachTime() {
        assertNotEquals(cipher.encrypt("same"), cipher.encrypt("same"));
    }

    @Test
    void detectsTampering() {
        byte[] raw = Base64.getDecoder().decode(cipher.encrypt("secret").substring(3));
        raw[raw.length - 1] ^= 1;

        assertThrows(IllegalStateException.class,
                () -> cipher.decrypt("v1:" + Base64.getEncoder().encodeToString(raw)));
    }

    @Test
    void rejectsTruncatedValues() {
        assertThrows(IllegalStateException.class, () -> cipher.decrypt("v1:garbage"));
        assertThrows(IllegalStateException.class, () -> cipher.decrypt("plain text"));
    }

    @Test
    void cannotDecryptWithAnotherKey() {
        byte[] otherKey = new byte[32];
        otherKey[0] = 1;
        String stored = new CredentialCipher(Base64.getEncoder().encodeToString(otherKey)).encrypt("secret");

        assertThrows(IllegalStateException.class, () -> cipher.decrypt(stored));
    }

    @Test
    void missingOrWrongSizeKeyIsAConfigurationError() {
        assertThrows(ConfigurationException.class, () -> new CredentialCipher("").encrypt("x"));
        assertThrows(ConfigurationException.class,
                () -> new CredentialCipher(Base64.getEncoder().encodeToString(new byte[16])).encrypt("x"));
        assertThrows(ConfigurationException.class, () -> new CredentialCipher("not base64!").encrypt("x"));
    }
}
