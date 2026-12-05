
package com.template.spring_service_template.infrastructureShared.ratelimit.model;

import java.util.Objects;

public record RateLimitKey(
        String policyName,
        RateLimitKeyType keyType,
        String identity
) {

    public RateLimitKey {
        Objects.requireNonNull(policyName, "Policy name cannot be null");
        Objects.requireNonNull(keyType, "Key type cannot be null");
        Objects.requireNonNull(identity, "Identity cannot be null");

        policyName = policyName.trim();
        identity = identity.trim();

        if (policyName.isBlank()) {
            throw new IllegalArgumentException(
                    "Policy name cannot be blank"
            );
        }

        if (identity.isBlank()) {
            throw new IllegalArgumentException(
                    "Rate-limit identity cannot be blank"
            );
        }
    }
}
