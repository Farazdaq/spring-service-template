package com.template.spring_service_template.infrastructureShared.security.cryptography.encryption;

public interface EncryptionService {

    String encrypt(byte[] plaintext);

    byte[] decrypt(String encryptedValue);
}