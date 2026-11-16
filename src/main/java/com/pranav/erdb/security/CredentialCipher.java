package com.pranav.erdb.security;

import com.pranav.erdb.errors.ConfigurationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Encrypts stored secrets such as database passwords with AES-256-GCM. Each value gets a
 * random IV and is stored as "v1:" + base64(iv + ciphertext); the version prefix leaves room
 * to rotate the key later. GCM also detects tampering on decrypt.
 * <p>
 * The key is 32 random bytes, base64-encoded, from {@code app.security.credentials-key}.
 * If it changes or is lost, stored secrets can't be decrypted and must be entered again.
 */
@Component
public class CredentialCipher {

    private static final String VERSION_PREFIX = "v1:";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int KEY_BYTES = 32;

    private final SecureRandom secureRandom = new SecureRandom();
    private final String encodedKey;

    public CredentialCipher(@Value("${app.security.credentials-key:}") String encodedKey) {
        this.encodedKey = encodedKey;
    }

    public String encrypt(String plainText) {
        try {
            byte[] iv = new byte[IV_BYTES];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, iv));
            byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            byte[] combined = ByteBuffer.allocate(iv.length + cipherText.length).put(iv).put(cipherText).array();
            return VERSION_PREFIX + Base64.getEncoder().encodeToString(combined);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Couldn't encrypt the value", e);
        }
    }

    /**
     * @throws IllegalStateException when the value was encrypted with another key or altered
     */
    public String decrypt(String stored) {
        if (stored == null || !stored.startsWith(VERSION_PREFIX)) {
            throw new IllegalStateException("Unrecognised encrypted value");
        }
        try {
            ByteBuffer combined = ByteBuffer.wrap(Base64.getDecoder().decode(stored.substring(VERSION_PREFIX.length())));
            if (combined.remaining() < IV_BYTES + TAG_BITS / 8) {
                throw new IllegalStateException("Encrypted value is too short");
            }
            byte[] iv = new byte[IV_BYTES];
            combined.get(iv);
            byte[] cipherText = new byte[combined.remaining()];
            combined.get(cipherText);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(cipherText), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Stored secret can't be decrypted; it may have been saved with another key", e);
        }
    }

    private SecretKeySpec key() {
        if (encodedKey == null || encodedKey.isBlank()) {
            throw new ConfigurationException("Connection passwords can't be stored: set app.security.credentials-key "
                    + "(32 random bytes, base64-encoded)");
        }
        byte[] key;
        try {
            key = Base64.getDecoder().decode(encodedKey.trim());
        } catch (IllegalArgumentException e) {
            throw new ConfigurationException("app.security.credentials-key must be base64-encoded");
        }
        if (key.length != KEY_BYTES) {
            throw new ConfigurationException("app.security.credentials-key must be 32 bytes once decoded");
        }
        return new SecretKeySpec(key, "AES");
    }
}
