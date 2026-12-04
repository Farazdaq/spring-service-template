package com.template.spring_service_template.infrastructureShared.security.authentication.apiKey;

import com.template.spring_service_template.infrastructureShared.security.authentication.AuthenticationMechanism;
import com.template.spring_service_template.infrastructureShared.security.authentication.principal.ClientPrincipal;

import org.springframework.security.authentication.BadCredentialsException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import java.time.Instant;

import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ApiKeyValidator {

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private static final Pattern API_KEY_PATTERN =
            Pattern.compile(
                    "^sk_live_([a-f0-9]{32})\\.([A-Za-z0-9_-]{43})$"
            );

    private final ApiKeyCredentialStore credentialStore;

    private final Map<String, String> peppers;

    public ApiKeyValidator(
            ApiKeyCredentialStore credentialStore,
            Map<String, String> peppers
    ) {

        this.credentialStore = credentialStore;

        this.peppers = Map.copyOf(peppers);
    }

    public ClientPrincipal validate(String presentedApiKey) {

        if (presentedApiKey == null || presentedApiKey.isBlank()) {
            throw invalidCredentials();
        }

        Matcher matcher = API_KEY_PATTERN.matcher(presentedApiKey);

        if (!matcher.matches()) {
            throw invalidCredentials();
        }

        String keyId = matcher.group(1);

        String secret = matcher.group(2);

        ApiKeyCredential credential =
                credentialStore.findByKeyId(keyId)
                        .orElseThrow(this::invalidCredentials);

        if (!credential.isUsable(Instant.now())) {
            throw invalidCredentials();
        }

        String pepper = peppers.get(credential.pepperVersion());

        if (pepper == null || pepper.isBlank()) {
            throw invalidCredentials();
        }

        byte[] expectedDigest;

        byte[] actualDigest;

        try {

            expectedDigest =
                    HexFormat.of().parseHex(credential.secretDigest());

            if (expectedDigest.length != 32) {
                throw invalidCredentials();
            }

            byte[] secretBytes =
                    Base64.getUrlDecoder().decode(secret);

            if (secretBytes.length != 32) {
                throw invalidCredentials();
            }

            byte[] pepperBytes =
                    Base64.getDecoder().decode(pepper);

            if (pepperBytes.length < 32) {
                throw invalidCredentials();
            }

            actualDigest = calculateHmac(
                    secretBytes,
                    pepperBytes
            );

        } catch (IllegalArgumentException exception) {

            throw invalidCredentials();
        }

        if (!MessageDigest.isEqual(
                expectedDigest,
                actualDigest
        )) {

            throw invalidCredentials();
        }

        return new ClientPrincipal(
                "client:" + credential.clientId(),
                credential.clientId(),
                credential.displayName(),
                credential.tenantId(),
                credential.scopes(),
                AuthenticationMechanism.API_KEY,
                Instant.now()
        );
    }

    private byte[] calculateHmac(
            byte[] secret,
            byte[] pepper
    ) {

        try {

            Mac mac = Mac.getInstance(HMAC_ALGORITHM);

            SecretKeySpec key = new SecretKeySpec(
                    pepper,
                    HMAC_ALGORITHM
            );

            mac.init(key);

            return mac.doFinal(secret);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Unable to calculate API key digest.",
                    exception
            );
        }
    }

    private BadCredentialsException invalidCredentials() {

        return new BadCredentialsException(
                "Invalid API key."
        );
    }
}