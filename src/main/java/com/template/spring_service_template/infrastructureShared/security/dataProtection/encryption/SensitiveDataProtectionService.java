
package com.template.spring_service_template.infrastructureShared.security.dataProtection.encryption;

public interface SensitiveDataProtectionService {

    String encrypt(String plaintext);

    String decrypt(String encryptedValue);
}
