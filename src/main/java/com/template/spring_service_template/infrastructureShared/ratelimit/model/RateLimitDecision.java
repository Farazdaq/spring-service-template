
package com.template.spring_service_template.infrastructureShared.ratelimit.model;

import java.time.Duration;
import java.util.Objects;

public record RateLimitDecision(
        boolean allowed,
        long limit,
        long remaining,
        Duration retryAfter,
        Duration resetAfter
) {

    public RateLimitDecision {
        if (limit < 0) {
            throw new IllegalArgumentException(
                    "Limit cannot be negative"
            );
        }

        if (remaining < 0 || remaining > limit) {
            throw new IllegalArgumentException(
                    "Remaining tokens must be between zero and limit"
            );
        }

        Objects.requireNonNull(
                retryAfter,
                "Retry-after duration cannot be null"
        );

        Objects.requireNonNull(
                resetAfter,
                "Reset duration cannot be null"
        );

        if (retryAfter.isNegative() || resetAfter.isNegative()) {
            throw new IllegalArgumentException(
                    "Decision durations cannot be negative"
            );
        }

        if (allowed && !retryAfter.isZero()) {
            throw new IllegalArgumentException(
                    "An allowed request cannot have a retry delay"
            );
        }
    }

    public static RateLimitDecision unlimited() {
        return new RateLimitDecision(
                true,
                0,
                0,
                Duration.ZERO,
                Duration.ZERO
        );
    }
}
