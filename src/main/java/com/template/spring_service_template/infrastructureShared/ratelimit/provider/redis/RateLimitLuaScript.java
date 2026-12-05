
package com.template.spring_service_template.infrastructureShared.ratelimit.provider.redis;

import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.List;

public final class RateLimitLuaScript {

    private static final String SCRIPT = """
            local key = KEYS[1]

            local capacity = tonumber(ARGV[1])
            local refill_tokens = tonumber(ARGV[2])
            local refill_period_ms = tonumber(ARGV[3])
            local ttl_ms = tonumber(ARGV[4])

            if not capacity or capacity <= 0 then
                return redis.error_reply('Invalid bucket capacity')
            end

            if not refill_tokens or refill_tokens <= 0 then
                return redis.error_reply('Invalid refill tokens')
            end

            if not refill_period_ms or refill_period_ms <= 0 then
                return redis.error_reply('Invalid refill period')
            end

            -- Use Redis server time so application instance clocks
            -- cannot cause inconsistent refill calculations.
            local redis_time = redis.call('TIME')

            local now_ms =
                (tonumber(redis_time[1]) * 1000) +
                math.floor(tonumber(redis_time[2]) / 1000)

            local stored_tokens = redis.call('HGET', key, 'tokens')
            local stored_refill = redis.call('HGET', key, 'last_refill_ms')

            local tokens = capacity
            local last_refill_ms = now_ms

            if stored_tokens and stored_refill then
                tokens = tonumber(stored_tokens) or capacity
                last_refill_ms = tonumber(stored_refill) or now_ms
            end

            -- Protect against clock/state anomalies.
            if tokens < 0 then
                tokens = 0
            end

            if tokens > capacity then
                tokens = capacity
            end

            local elapsed_ms = math.max(0, now_ms - last_refill_ms)

            -- Refill proportionally over time.
            local restored_tokens =
                (elapsed_ms * refill_tokens) / refill_period_ms

            tokens = math.min(capacity, tokens + restored_tokens)

            local allowed = 0
            local retry_after_ms = 0

            if tokens >= 1 then
                tokens = tokens - 1
                allowed = 1
            else
                retry_after_ms = math.ceil(
                    ((1 - tokens) * refill_period_ms) / refill_tokens
                )
            end

            -- Time until the bucket becomes completely full.
            local reset_after_ms = math.ceil(
                ((capacity - tokens) * refill_period_ms) / refill_tokens
            )

            redis.call(
                'HSET',
                key,
                'tokens', tostring(tokens),
                'last_refill_ms', tostring(now_ms)
            )

            -- Keep the state long enough to refill the entire bucket.
            redis.call('PEXPIRE', key, ttl_ms)

            return {
                allowed,
                math.floor(tokens),
                retry_after_ms,
                reset_after_ms
            }
            """;

    private RateLimitLuaScript() {
    }

    public static DefaultRedisScript<List> create() {
        return new DefaultRedisScript<>(SCRIPT, List.class);
    }
}
