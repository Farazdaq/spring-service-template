
package com.template.spring_service_template.infrastructureShared.ratelimit.application;

import com.template.spring_service_template.infrastructureShared.ratelimit.config.RateLimitProperties;
import com.template.spring_service_template.infrastructureShared.ratelimit.contract.RateLimitService;
import com.template.spring_service_template.infrastructureShared.ratelimit.contract.RateLimitStore;
import com.template.spring_service_template.infrastructureShared.ratelimit.exception.RateLimitConfigurationException;
import com.template.spring_service_template.infrastructureShared.ratelimit.exception.RateLimitProviderException;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitDecision;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitKey;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitKeyType;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitPolicy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

@Service
public class DefaultRateLimitService implements RateLimitService {

    private static final Logger log =
            LoggerFactory.getLogger(DefaultRateLimitService.class);

    private final RateLimitStore rateLimitStore;
    private final RateLimitProperties properties;

    public DefaultRateLimitService(
            RateLimitStore rateLimitStore,
            RateLimitProperties properties
    ) {
        this.rateLimitStore = rateLimitStore;
        this.properties = properties;
    }

    @Override
    public RateLimitDecision check(
            String policyName,
            RateLimitKeyType keyType,
            String identity
    ) {

        /*
         * 1. Check global rate-limit configuration.
         */
        if (!properties.isEnabled()) {
            return RateLimitDecision.unlimited();
        }

        /*
         * 2. Validate request arguments.
         */
        validateArguments(policyName, keyType, identity);

        /*
         * 3. Retrieve the requested policy.
         */
        RateLimitProperties.Policy configuredPolicy =
                findPolicy(policyName);

        /*
         * 4. A disabled policy does not consume Redis tokens.
         */
        if (!configuredPolicy.isEnabled()) {
            return RateLimitDecision.unlimited();
        }

        /*
         * 5. Convert Spring configuration into a domain policy.
         */
        RateLimitPolicy policy = toDomainPolicy(
                policyName,
                configuredPolicy
        );

        /*
         * 6. Create the bucket identity.
         */
        RateLimitKey key = new RateLimitKey(
                policy.name(),
                keyType,
                identity
        );

        /*
         * 7. Consume a token from the configured provider.
         */
        try {

            return rateLimitStore.consume(policy, key);

        } catch (RateLimitProviderException exception) {

            /*
             * 8. Apply the configured provider failure strategy.
             */
            if (properties.isFailOpen()) {

                log.error(
                        "Rate-limit provider failed. Allowing request because "
                                + "platform.ratelimit.fail-open=true. "
                                + "Policy: {}, key type: {}",
                        policyName,
                        keyType,
                        exception
                );

                return RateLimitDecision.unlimited();
            }

            log.error(
                    "Rate-limit provider failed. Rejecting request because "
                            + "platform.ratelimit.fail-open=false. "
                            + "Policy: {}, key type: {}",
                    policyName,
                    keyType,
                    exception
            );

            throw exception;
        }
    }

    private void validateArguments(
            String policyName,
            RateLimitKeyType keyType,
            String identity
    ) {

        if (policyName == null || policyName.isBlank()) {
            throw new IllegalArgumentException(
                    "Rate-limit policy name cannot be blank."
            );
        }

        if (keyType == null) {
            throw new IllegalArgumentException(
                    "Rate-limit key type cannot be null."
            );
        }

        if (identity == null || identity.isBlank()) {
            throw new IllegalArgumentException(
                    "Rate-limit identity cannot be blank."
            );
        }
    }

    private RateLimitProperties.Policy findPolicy(String policyName) {

        Map<String, RateLimitProperties.Policy> policies =
                properties.getPolicies();

        if (policies == null || policies.isEmpty()) {
            throw new RateLimitConfigurationException(
                    "No rate-limit policies have been configured."
            );
        }

        RateLimitProperties.Policy policy = policies.get(policyName);

        if (policy == null) {
            throw new RateLimitConfigurationException(
                    "Rate-limit policy '" + policyName
                            + "' does not exist."
            );
        }

        return policy;
    }

    private RateLimitPolicy toDomainPolicy(
            String policyName,
            RateLimitProperties.Policy configuredPolicy
    ) {

        Duration refillPeriod = configuredPolicy.getRefillPeriod();

        if (refillPeriod == null) {
            throw new RateLimitConfigurationException(
                    "Refill period is missing for policy: " + policyName
            );
        }

        try {

            return new RateLimitPolicy(
                    policyName,
                    configuredPolicy.isEnabled(),
                    configuredPolicy.getCapacity(),
                    configuredPolicy.getRefillTokens(),
                    refillPeriod
            );

        } catch (IllegalArgumentException exception) {

            throw new RateLimitConfigurationException(
                    "Invalid configuration for rate-limit policy: "
                            + policyName,
                    exception
            );
        }
    }
}
