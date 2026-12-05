
package com.template.spring_service_template.infrastructureShared.ratelimit.web;

import com.template.spring_service_template.infrastructureShared.ratelimit.config.RateLimitProperties;
import com.template.spring_service_template.infrastructureShared.ratelimit.exception.RateLimitConfigurationException;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitKeyType;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitRuleMatch;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

@Component
public class RateLimitRuleMatcher {

    private final RateLimitProperties properties;
    private final AntPathMatcher pathMatcher;

    public RateLimitRuleMatcher(RateLimitProperties properties) {
        this.properties = properties;
        this.pathMatcher = new AntPathMatcher();
    }

    public RateLimitRuleMatch match(HttpServletRequest request) {

        Objects.requireNonNull(request, "HTTP request cannot be null");

        String requestPath = resolveRequestPath(request);
        String requestMethod = resolveRequestMethod(request);

        List<RateLimitProperties.Rule> rules = properties.getRules();

        if (rules != null && !rules.isEmpty()) {

            Optional<RateLimitProperties.Rule> matchingRule = rules.stream()
                    .filter(Objects::nonNull)
                    .filter(rule -> matchesPath(rule, requestPath))
                    .filter(rule -> matchesMethod(rule, requestMethod))
                    .sorted(mostSpecificFirst(requestPath))
                    .findFirst();

            if (matchingRule.isPresent()) {
                return toMatch(matchingRule.get());
            }
        }

        return defaultMatch();
    }

    private boolean matchesPath(
            RateLimitProperties.Rule rule,
            String requestPath
    ) {

        String pattern = rule.getPathPattern();

        if (pattern == null || pattern.isBlank()) {
            return false;
        }

        return pathMatcher.match(pattern.trim(), requestPath);
    }

    private boolean matchesMethod(
            RateLimitProperties.Rule rule,
            String requestMethod
    ) {

        List<String> methods = rule.getMethods();

        if (methods == null || methods.isEmpty()) {
            return true;
        }

        return methods.stream()
                .filter(Objects::nonNull)
                .anyMatch(method ->
                        method.trim().equalsIgnoreCase(requestMethod)
                );
    }

    private Comparator<RateLimitProperties.Rule> mostSpecificFirst(
            String requestPath
    ) {

        Comparator<String> patternComparator =
                pathMatcher.getPatternComparator(requestPath);

        return (first, second) -> patternComparator.compare(
                first.getPathPattern(),
                second.getPathPattern()
        );
    }

    private RateLimitRuleMatch toMatch(
            RateLimitProperties.Rule rule
    ) {

        String policyName = rule.getPolicy();

        if (policyName == null || policyName.isBlank()) {
            throw new RateLimitConfigurationException(
                    "A matching rate-limit rule has no policy configured"
            );
        }

        RateLimitKeyType keyType = resolveKeyType(rule.getKeyType());

        return new RateLimitRuleMatch(policyName, keyType);
    }

    /**
     * Converts the configured String into RateLimitKeyType.
     */
    private RateLimitKeyType resolveKeyType(String configuredKeyType) {

        if (configuredKeyType == null || configuredKeyType.isBlank()) {
            throw new RateLimitConfigurationException(
                    "A matching rate-limit rule has no key type configured"
            );
        }

        try {
            return RateLimitKeyType.valueOf(
                    configuredKeyType.trim().toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException exception) {

            throw new RateLimitConfigurationException(
                    "Invalid rate-limit key type: " + configuredKeyType
            );
        }
    }

    private RateLimitRuleMatch defaultMatch() {

        String defaultPolicy = properties.getDefaultPolicy();

        if (defaultPolicy == null || defaultPolicy.isBlank()) {
            throw new RateLimitConfigurationException(
                    "The default rate-limit policy is not configured"
            );
        }

        return new RateLimitRuleMatch(
                defaultPolicy,
                RateLimitKeyType.IP
        );
    }

    private String resolveRequestPath(HttpServletRequest request) {

        String requestUri = request.getRequestURI();
        String contextPath = request.getContextPath();

        if (requestUri == null || requestUri.isBlank()) {
            throw new IllegalArgumentException(
                    "HTTP request URI cannot be blank"
            );
        }

        if (contextPath != null
                && !contextPath.isBlank()
                && requestUri.startsWith(contextPath)) {

            requestUri = requestUri.substring(contextPath.length());
        }

        return requestUri.isBlank() ? "/" : requestUri;
    }

    private String resolveRequestMethod(HttpServletRequest request) {

        String method = request.getMethod();

        if (method == null || method.isBlank()) {
            throw new IllegalArgumentException(
                    "HTTP request method cannot be blank"
            );
        }

        return method.toUpperCase(Locale.ROOT);
    }
}
