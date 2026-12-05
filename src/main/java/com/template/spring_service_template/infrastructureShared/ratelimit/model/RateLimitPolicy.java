
package com.template.spring_service_template.infrastructureShared.ratelimit.model;

import java.time.Duration;
import java.util.Objects;

public record RateLimitPolicy(
        String name,
        boolean enabled,
        long capacity,
        long refillTokens,
        Duration refillPeriod
) {

    public RateLimitPolicy {
        Objects.requireNonNull(name, "Policy name cannot be null");
        Objects.requireNonNull(
                refillPeriod,
                "Refill period cannot be null"
        );

        name = name.trim();

        if (name.isBlank()) {
            throw new IllegalArgumentException(
                    "Policy name cannot be blank"
            );
        }

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be greater than zero"
            );
        }

        if (refillTokens <= 0) {
            throw new IllegalArgumentException(
                    "Refill tokens must be greater than zero"
            );
        }

        if (refillPeriod.isZero() || refillPeriod.isNegative()) {
            throw new IllegalArgumentException(
                    "Refill period must be positive"
            );
        }

        if (refillPeriod.toMillis() <= 0) {
            throw new IllegalArgumentException(
                    "Refill period must be at least one millisecond"
            );
        }
    }
}
