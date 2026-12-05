
package com.template.spring_service_template.infrastructureShared.ratelimit.contract;

import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitDecision;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitKey;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitPolicy;

/**
 * Persistence contract for rate-limit state.
 *
 * Implementations are responsible for atomically consuming
 * tokens and returning the resulting decision.
 */
public interface RateLimitStore {

    RateLimitDecision consume(
            RateLimitPolicy policy,
            RateLimitKey key
    );
}
