package com.template.spring_service_template.infrastructureShared.security.authentication.apiKey;

import java.time.Instant;
import java.util.Set;

public record ApiKeyCredential(

        String keyId,

        String secretDigest,

        String pepperVersion,

        String clientId,

        String displayName,

        String tenantId,

        Set<String> scopes,

        Instant expiresAt,

        Instant revokedAt,

        boolean enabled

) {

    public ApiKeyCredential {

        scopes = scopes == null
                ? Set.of()
                : Set.copyOf(scopes);
    }

    public boolean isExpired(Instant now) {

        return expiresAt != null && !now.isBefore(expiresAt);
    }

    public boolean isRevoked() {

        return revokedAt != null;
    }

    public boolean isUsable(Instant now) {

        return enabled
                && !isExpired(now)
                && !isRevoked();
    }
}