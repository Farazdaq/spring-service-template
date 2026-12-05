package com.template.spring_service_template.infrastructureShared.ratelimit.model;

import java.util.Objects;

/**
 * Represents the rate-limit configuration selected for an HTTP request.
 */
public record RateLimitRuleMatch(
        String policyName,
        RateLimitKeyType keyType
) {

    public RateLimitRuleMatch {

        Objects.requireNonNull(policyName, "Policy name cannot be null");
        Objects.requireNonNull(keyType, "Key type cannot be null");

        policyName = policyName.trim();

        if (policyName.isBlank()) {
            throw new IllegalArgumentException(
                    "Policy name cannot be blank"
            );
        }
    }
}