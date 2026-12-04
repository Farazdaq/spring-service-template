package com.template.spring_service_template.infrastructureShared.security.cryptography.hashing;

import javax.crypto.SecretKey;

public interface HmacService {

    byte[] hmacSha256(byte[] data, SecretKey key);

    boolean verifyHmacSha256(
            byte[] data,
            byte[] expectedMac,
            SecretKey key
    );
}