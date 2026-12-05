
package com.template.spring_service_template.infrastructureShared.ratelimit.provider.redis;

import com.template.spring_service_template.infrastructureShared.ratelimit.contract.RateLimitStore;
import com.template.spring_service_template.infrastructureShared.ratelimit.exception.RateLimitProviderException;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitDecision;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitKey;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

@Repository
public class RedisRateLimitStore implements RateLimitStore {

    private final StringRedisTemplate redisTemplate;
    private final String keyPrefix;
    private final DefaultRedisScript<List> script;

    public RedisRateLimitStore(
            StringRedisTemplate redisTemplate,
            @Value("${platform.ratelimit.key-prefix:spring_service_template:ratelimit:}")
            String keyPrefix
    ) {
        this.redisTemplate = redisTemplate;
        this.keyPrefix = keyPrefix;
        this.script = RateLimitLuaScript.create();
    }

    @Override
    public RateLimitDecision consume(
            RateLimitPolicy policy,
            RateLimitKey key
    ) {
        Objects.requireNonNull(policy, "Policy cannot be null");
        Objects.requireNonNull(key, "Rate-limit key cannot be null");

        if (!policy.enabled()) {
            return RateLimitDecision.unlimited();
        }

        if (!policy.name().equals(key.policyName())) {
            throw new IllegalArgumentException(
                    "Policy name and rate-limit key policy name must match"
            );
        }

        try {
            long refillPeriodMillis = policy.refillPeriod().toMillis();

            long ttlMillis = calculateTtl(policy);

            String redisKey = buildRedisKey(key);

            List<?> result = redisTemplate.execute(
                    script,
                    List.of(redisKey),
                    Long.toString(policy.capacity()),
                    Long.toString(policy.refillTokens()),
                    Long.toString(refillPeriodMillis),
                    Long.toString(ttlMillis)
            );

            return mapDecision(result, policy);

        } catch (DataAccessException exception) {
            throw new RateLimitProviderException(
                    "Redis rate-limit operation failed.",
                    exception
            );
        } catch (RateLimitProviderException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new RateLimitProviderException(
                    "Unable to execute Redis rate-limit operation.",
                    exception
            );
        }
    }

    private String buildRedisKey(RateLimitKey key) {
        String identityHash = sha256(
                key.keyType().name() + ":" + key.identity()
        );

        return keyPrefix
                + key.policyName()
                + ":"
                + key.keyType().name()
                + ":"
                + identityHash;
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    value.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable.",
                    exception
            );
        }
    }

    private long calculateTtl(RateLimitPolicy policy) {
        long capacity = policy.capacity();
        long refillTokens = policy.refillTokens();
        long refillPeriodMillis = policy.refillPeriod().toMillis();

        // Time required to refill the complete bucket.
        long fullRefillMillis = Math.ceil(
                ((double) capacity * refillPeriodMillis) / refillTokens
        ) > Long.MAX_VALUE
                ? Long.MAX_VALUE
                : (long) Math.ceil(
                ((double) capacity * refillPeriodMillis) / refillTokens
        );

        // Keep one additional refill period as a safety margin.
        try {
            return Math.addExact(fullRefillMillis, refillPeriodMillis);
        } catch (ArithmeticException exception) {
            return Long.MAX_VALUE;
        }
    }

    private RateLimitDecision mapDecision(
            List<?> result,
            RateLimitPolicy policy
    ) {
        if (result == null || result.size() != 4) {
            throw new RateLimitProviderException(
                    "Redis returned an invalid rate-limit result."
            );
        }

        long allowed = toLong(result.get(0));
        long remaining = toLong(result.get(1));
        long retryAfterMillis = toLong(result.get(2));
        long resetAfterMillis = toLong(result.get(3));

        if ((allowed != 0 && allowed != 1)
                || remaining < 0
                || remaining > policy.capacity()
                || retryAfterMillis < 0
                || resetAfterMillis < 0) {
            throw new RateLimitProviderException(
                    "Redis returned invalid rate-limit values."
            );
        }

        return new RateLimitDecision(
                allowed == 1,
                policy.capacity(),
                remaining,
                Duration.ofMillis(retryAfterMillis),
                Duration.ofMillis(resetAfterMillis)
        );
    }

    private long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }

        if (value instanceof String string) {
            return Long.parseLong(string);
        }

        throw new RateLimitProviderException(
                "Unexpected Redis result type: "
                        + (value == null
                        ? "null"
                        : value.getClass().getName())
        );
    }
}
