package com.template.spring_service_template.infrastructureShared.security.cryptography.keys;

import com.template.spring_service_template.infrastructureShared.security.cryptography.config.CryptographyProperties;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

public class ConfiguredEncryptionKeyProvider
        implements EncryptionKeyProvider {

    private static final String ALGORITHM = "AES";

    private final String activeKeyId;

    private final Map<String, SecretKey> keys;

    public ConfiguredEncryptionKeyProvider(
            CryptographyProperties properties
    ) {

        this.activeKeyId = properties.getActiveKeyId();

        if (activeKeyId == null || activeKeyId.isBlank()) {
            throw new IllegalStateException(
                    "An active encryption key ID must be configured."
            );
        }

        if (properties.getKeys() == null
                || properties.getKeys().isEmpty()) {
            throw new IllegalStateException(
                    "At least one encryption key must be configured."
            );
        }

        Map<String, SecretKey> loadedKeys = new HashMap<>();

        properties.getKeys().forEach((keyId, encodedKey) -> {

            if (keyId == null || !keyId.matches("[a-zA-Z0-9_-]+")) {
                throw new IllegalStateException(
                        "Invalid encryption key ID."
                );
            }

            if (encodedKey == null || encodedKey.isBlank()) {
                throw new IllegalStateException(
                        "Encryption key cannot be empty: " + keyId
                );
            }

            byte[] decodedKey;

            try {
                decodedKey = Base64.getDecoder().decode(encodedKey);
            } catch (IllegalArgumentException exception) {
                throw new IllegalStateException(
                        "Encryption key is not valid Base64: " + keyId,
                        exception
                );
            }

            if (decodedKey.length != 32) {
                throw new IllegalStateException(
                        "AES-256 requires exactly 32 bytes: " + keyId
                );
            }

            loadedKeys.put(
                    keyId,
                    new SecretKeySpec(decodedKey, ALGORITHM)
            );
        });

        if (!loadedKeys.containsKey(activeKeyId)) {
            throw new IllegalStateException(
                    "The active encryption key is not configured."
            );
        }

        this.keys = Map.copyOf(loadedKeys);
    }

    @Override
    public String getActiveKeyId() {
        return activeKeyId;
    }

    @Override
    public SecretKey getKey(String keyId) {

        SecretKey key = keys.get(keyId);

        if (key == null) {
            throw new IllegalArgumentException(
                    "Unknown encryption key ID."
            );
        }

        return key;
    }
}