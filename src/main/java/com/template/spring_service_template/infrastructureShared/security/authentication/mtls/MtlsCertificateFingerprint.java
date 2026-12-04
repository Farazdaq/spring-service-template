package com.template.spring_service_template.infrastructureShared.security.authentication.mtls;

import java.security.cert.X509Certificate;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class MtlsCertificateFingerprint {

    private MtlsCertificateFingerprint() {
    }

    public static String sha256(X509Certificate certificate) {

        if (certificate == null) {
            throw new IllegalArgumentException(
                    "X.509 certificate cannot be null."
            );
        }

        try {
            byte[] certificateBytes = certificate.getEncoded();

            byte[] fingerprint = MessageDigest
                    .getInstance("SHA-256")
                    .digest(certificateBytes);

            return HexFormat.of().formatHex(fingerprint);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is not available.",
                    exception
            );
        } catch (java.security.cert.CertificateEncodingException exception) {
            throw new IllegalArgumentException(
                    "Unable to encode X.509 certificate.",
                    exception
            );
        }
    }
}