package com.template.spring_service_template.infrastructureShared.ratelimit.exception;

/**
 * Raised when the requested rate-limit identity cannot be resolved.
 *
 * This prevents unrelated requests from accidentally sharing
 * a single rate-limit bucket.
 */
public class RateLimitIdentityNotFoundException extends RuntimeException {

    public RateLimitIdentityNotFoundException(String message) {
        super(message);
    }
}