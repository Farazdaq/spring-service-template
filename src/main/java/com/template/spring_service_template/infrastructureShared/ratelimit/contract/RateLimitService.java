
package com.template.spring_service_template.infrastructureShared.ratelimit.contract;

import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitDecision;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitKeyType;

/**
 * Application-level rate-limit service.
 *
 * Business modules use this contract without knowing
 * how rate-limit state is stored.
 */
public interface RateLimitService {

    RateLimitDecision check(
            String policyName,
            RateLimitKeyType keyType,
            String identity
    );
}
