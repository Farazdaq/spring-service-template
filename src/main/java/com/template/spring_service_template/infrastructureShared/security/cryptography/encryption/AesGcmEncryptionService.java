package com.template.spring_service_template.infrastructureShared.security.cryptography.encryption;

import com.template.spring_service_template.infrastructureShared.security.cryptography.keys.EncryptionKeyProvider;
import com.template.spring_service_template.infrastructureShared.security.cryptography.random.SecureRandomGenerator;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class AesGcmEncryptionService implements EncryptionService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";

    private static final String FORMAT_VERSION = "a1";

    private static final int NONCE_LENGTH = 12;

    private static final int TAG_LENGTH_BITS = 128;

    private final EncryptionKeyProvider keyProvider;

    public AesGcmEncryptionService(
            EncryptionKeyProvider keyProvider
    ) {
        this.keyProvider = keyProvider;
    }

    @Override
    public String encrypt(byte[] plaintext) {

        if (plaintext == null) {
            throw new IllegalArgumentException(
                    "Plaintext cannot be null."
            );
        }

        try {

            String keyId = keyProvider.getActiveKeyId();

            SecretKey key = keyProvider.getKey(keyId);

            byte[] nonce = SecureRandomGenerator.generateBytes(
                    NONCE_LENGTH
            );

            String header = FORMAT_VERSION + "." + keyId;

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    key,
                    new GCMParameterSpec(TAG_LENGTH_BITS, nonce)
            );

            cipher.updateAAD(
                    header.getBytes(StandardCharsets.UTF_8)
            );

            byte[] ciphertext = cipher.doFinal(plaintext);

            Base64.Encoder encoder = Base64.getUrlEncoder()
                    .withoutPadding();

            return header
                    + "."
                    + encoder.encodeToString(nonce)
                    + "."
                    + encoder.encodeToString(ciphertext);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Unable to encrypt data.",
                    exception
            );
        }
    }

    @Override
    public byte[] decrypt(String encryptedValue) {

        if (encryptedValue == null || encryptedValue.isBlank()) {
            throw new IllegalArgumentException(
                    "Encrypted value cannot be empty."
            );
        }

        try {

            String[] parts = encryptedValue.split("\\.", -1);

            if (parts.length != 4
                    || !FORMAT_VERSION.equals(parts[0])) {
                throw new IllegalArgumentException(
                        "Unsupported encrypted data format."
                );
            }

            String keyId = parts[1];

            String header = parts[0] + "." + keyId;

            Base64.Decoder decoder = Base64.getUrlDecoder();

            byte[] nonce = decoder.decode(parts[2]);

            byte[] ciphertext = decoder.decode(parts[3]);

            if (nonce.length != NONCE_LENGTH) {
                throw new IllegalArgumentException(
                        "Invalid encryption nonce."
                );
            }

            if (ciphertext.length < 16) {
                throw new IllegalArgumentException(
                        "Invalid encrypted payload."
                );
            }

            SecretKey key = keyProvider.getKey(keyId);

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            cipher.init(
                    Cipher.DECRYPT_MODE,
                    key,
                    new GCMParameterSpec(TAG_LENGTH_BITS, nonce)
            );

            cipher.updateAAD(
                    header.getBytes(StandardCharsets.UTF_8)
            );

            return cipher.doFinal(ciphertext);

        } catch (Exception exception) {

            throw new IllegalArgumentException(
                    "Unable to decrypt data.",
                    exception
            );
        }
    }
}