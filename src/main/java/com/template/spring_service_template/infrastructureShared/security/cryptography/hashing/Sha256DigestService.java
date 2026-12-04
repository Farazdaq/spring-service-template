package com.template.spring_service_template.infrastructureShared.security.cryptography.hashing;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public class Sha256DigestService implements DigestService {

    @Override
    public byte[] sha256(byte[] data) {

        if (data == null) {
            throw new IllegalArgumentException(
                    "Data cannot be null."
            );
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            return digest.digest(data);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 is unavailable.",
                    exception
            );
        }
    }

    @Override
    public String sha256Hex(byte[] data) {

        return HexFormat.of().formatHex(sha256(data));
    }
}