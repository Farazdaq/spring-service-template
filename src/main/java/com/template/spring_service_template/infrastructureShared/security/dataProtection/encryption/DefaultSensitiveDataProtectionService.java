
package com.template.spring_service_template.infrastructureShared.security.dataProtection.encryption;

import com.template.spring_service_template.infrastructureShared.security.cryptography.encryption.EncryptionService;

import java.nio.charset.StandardCharsets;

public class DefaultSensitiveDataProtectionService
        implements SensitiveDataProtectionService {

    private final EncryptionService encryptionService;

    public DefaultSensitiveDataProtectionService(
            EncryptionService encryptionService
    ) {
        this.encryptionService = encryptionService;
    }

    @Override
    public String encrypt(String plaintext) {

        if (plaintext == null) {
            return null;
        }

        return encryptionService.encrypt(
                plaintext.getBytes(StandardCharsets.UTF_8)
        );
    }

    @Override
    public String decrypt(String encryptedValue) {

        if (encryptedValue == null) {
            return null;
        }

        byte[] decrypted = encryptionService.decrypt(encryptedValue);

        return new String(
                decrypted,
                StandardCharsets.UTF_8
        );
    }
}
