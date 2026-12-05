
package com.template.spring_service_template.infrastructureShared.ratelimit.exception;

public class RateLimitProviderException extends RuntimeException {

    public RateLimitProviderException(String message) {
        super(message);
    }

    public RateLimitProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
