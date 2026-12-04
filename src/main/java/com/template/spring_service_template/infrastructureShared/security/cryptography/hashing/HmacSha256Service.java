package com.template.spring_service_template.infrastructureShared.security.cryptography.hashing;

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;

public class HmacSha256Service implements HmacService {

    private static final String ALGORITHM = "HmacSHA256";

    @Override
    public byte[] hmacSha256(byte[] data, SecretKey key) {

        if (data == null || key == null) {
            throw new IllegalArgumentException(
                    "Data and secret key are required."
            );
        }

        try {
            Mac mac = Mac.getInstance(ALGORITHM);

            mac.init(key);

            return mac.doFinal(data);

        } catch (GeneralSecurityException exception) {

            throw new IllegalStateException(
                    "Unable to calculate HMAC-SHA-256.",
                    exception
            );
        }
    }

    @Override
    public boolean verifyHmacSha256(
            byte[] data,
            byte[] expectedMac,
            SecretKey key
    ) {

        if (expectedMac == null) {
            return false;
        }

        byte[] actualMac = hmacSha256(data, key);

        return MessageDigest.isEqual(actualMac, expectedMac);
    }
}