package com.template.spring_service_template.infrastructureShared.security.cryptography.hashing;

public interface DigestService {

    byte[] sha256(byte[] data);

    String sha256Hex(byte[] data);
}