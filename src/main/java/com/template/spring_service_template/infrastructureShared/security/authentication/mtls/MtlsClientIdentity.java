
package com.template.spring_service_template.infrastructureShared.security.authentication.mtls;

import java.time.Instant;
import java.util.Set;

public record MtlsClientIdentity(
        String certificateFingerprint,
        String clientId,
        String displayName,
        String tenantId,
        Set<String> scopes,
        boolean enabled,
        Instant expiresAt,
        Instant revokedAt
) {

    public MtlsClientIdentity {
        scopes = scopes == null ? Set.of() : Set.copyOf(scopes);
    }

    public boolean isExpired(Instant now) {
        return expiresAt != null && !now.isBefore(expiresAt);
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isUsable(Instant now) {
        return enabled && !isExpired(now) && !isRevoked();
    }
}
