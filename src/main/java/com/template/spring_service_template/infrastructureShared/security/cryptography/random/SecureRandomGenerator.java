package com.template.spring_service_template.infrastructureShared.security.cryptography.random;

import java.security.SecureRandom;

public final class SecureRandomGenerator {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private SecureRandomGenerator() {
    }

    public static byte[] generateBytes(int length) {

        if (length <= 0) {
            throw new IllegalArgumentException(
                    "Length must be greater than zero."
            );
        }

        byte[] bytes = new byte[length];

        SECURE_RANDOM.nextBytes(bytes);

        return bytes;
    }
}