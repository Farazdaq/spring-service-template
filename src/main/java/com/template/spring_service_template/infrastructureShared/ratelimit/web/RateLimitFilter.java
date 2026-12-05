
package com.template.spring_service_template.infrastructureShared.ratelimit.web;

import com.template.spring_service_template.infrastructureShared.ratelimit.config.RateLimitProperties;
import com.template.spring_service_template.infrastructureShared.ratelimit.contract.RateLimitService;
import com.template.spring_service_template.infrastructureShared.ratelimit.exception.RateLimitIdentityNotFoundException;
import com.template.spring_service_template.infrastructureShared.ratelimit.key.RateLimitKeyResolver;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitDecision;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitKeyType;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitRuleMatch;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitProperties properties;
    private final RateLimitRuleMatcher ruleMatcher;
    private final RateLimitKeyResolver keyResolver;
    private final RateLimitService rateLimitService;

    public RateLimitFilter(
            RateLimitProperties properties,
            RateLimitRuleMatcher ruleMatcher,
            RateLimitKeyResolver keyResolver,
            RateLimitService rateLimitService
    ) {
        this.properties = properties;
        this.ruleMatcher = ruleMatcher;
        this.keyResolver = keyResolver;
        this.rateLimitService = rateLimitService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        if (!properties.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        RateLimitRuleMatch rule = ruleMatcher.match(request);

        RateLimitKeyType keyType = rule.keyType();

        String identity;

        try {
            identity = keyResolver.resolve(keyType, request);

        } catch (RateLimitIdentityNotFoundException exception) {

            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Unable to resolve the rate-limit identity"
            );

            return;
        }

        RateLimitDecision decision = rateLimitService.check(
                rule.policyName(),
                keyType,
                identity
        );

        addRateLimitHeaders(response, decision);

        if (!decision.allowed()) {
            writeTooManyRequests(response, decision);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void addRateLimitHeaders(
            HttpServletResponse response,
            RateLimitDecision decision
    ) {

        if (decision.limit() <= 0) {
            return;
        }

        response.setHeader(
                "RateLimit-Limit",
                String.valueOf(decision.limit())
        );

        response.setHeader(
                "RateLimit-Remaining",
                String.valueOf(decision.remaining())
        );

        response.setHeader(
                "RateLimit-Reset",
                String.valueOf(toSeconds(decision.resetAfter()))
        );
    }

    private void writeTooManyRequests(
            HttpServletResponse response,
            RateLimitDecision decision
    ) throws IOException {

        long retryAfterSeconds = Math.max(
                1,
                toSeconds(decision.retryAfter())
        );

        // HTTP 429 = Too Many Requests.
        response.setStatus(429);

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.setHeader(
                "Retry-After",
                String.valueOf(retryAfterSeconds)
        );

        response.setHeader(
                "Cache-Control",
                "no-store"
        );

        response.getWriter().write(
                "{"
                        + "\"status\":429,"
                        + "\"error\":\"Too Many Requests\","
                        + "\"message\":\"Rate limit exceeded. Please try again later.\","
                        + "\"retryAfter\":" + retryAfterSeconds
                        + "}"
        );
    }

    private long toSeconds(Duration duration) {

        if (duration == null || duration.isZero() || duration.isNegative()) {
            return 0;
        }

        long seconds = duration.getSeconds();

        if (duration.getNano() > 0) {
            seconds++;
        }

        return seconds;
    }
}
