package com.template.spring_service_template.infrastructureShared.security.cryptography.keys;

import javax.crypto.SecretKey;

public interface EncryptionKeyProvider {

    String getActiveKeyId();

    SecretKey getKey(String keyId);
}