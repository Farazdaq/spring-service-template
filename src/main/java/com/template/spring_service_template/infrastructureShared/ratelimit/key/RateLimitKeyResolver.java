package com.template.spring_service_template.infrastructureShared.ratelimit.key;

import com.template.spring_service_template.infrastructureShared.ratelimit.config.RateLimitProperties;
import com.template.spring_service_template.infrastructureShared.ratelimit.exception.RateLimitIdentityNotFoundException;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitKeyType;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class RateLimitKeyResolver {

    private final RateLimitProperties properties;
    private final TrustedProxyMatcher trustedProxyMatcher;

    public RateLimitKeyResolver(
            RateLimitProperties properties,
            TrustedProxyMatcher trustedProxyMatcher
    ) {
        this.properties = properties;
        this.trustedProxyMatcher = trustedProxyMatcher;
    }

    /**
     * Resolves the identity for the requested rate-limit key type.
     */
    public String resolve(
            RateLimitKeyType keyType,
            HttpServletRequest request
    ) {

        if (keyType == null) {
            throw new IllegalArgumentException("Rate limit key type cannot be null");
        }

        if (request == null) {
            throw new IllegalArgumentException("HTTP request cannot be null");
        }

        return switch (keyType) {
            case IP -> resolveClientIp(request);
            case USER -> resolveUserIdentity();
            case CLIENT -> resolveClientIdentity();
            case TENANT -> resolveTenantIdentity();
        };
    }

    /**
     * Resolves the client's IP address.
     *
     * Forwarded headers are considered only when:
     * 1. Forwarded headers are enabled.
     * 2. The immediate connecting address is a trusted proxy.
     */
    private String resolveClientIp(HttpServletRequest request) {

        String remoteAddress = request.getRemoteAddr();

        if (remoteAddress == null || remoteAddress.isBlank()) {
            throw new RateLimitIdentityNotFoundException(
                    "Unable to resolve the remote client IP address"
            );
        }

        if (!properties.isUseForwardedHeaders()) {
            return remoteAddress;
        }

        List<String> trustedProxies = properties.getTrustedProxies();

        if (!trustedProxyMatcher.isTrusted(remoteAddress, trustedProxies)) {
            return remoteAddress;
        }

        String forwardedFor = request.getHeader("X-Forwarded-For");

        if (forwardedFor == null || forwardedFor.isBlank()) {
            return remoteAddress;
        }

        return resolveForwardedAddress(remoteAddress, forwardedFor, trustedProxies);
    }

    /**
     * Walks the X-Forwarded-For chain from right to left.
     *
     * Each proxy must be trusted before the next address to its left
     * is accepted.
     */
    private String resolveForwardedAddress(
            String remoteAddress,
            String forwardedFor,
            List<String> trustedProxies
    ) {

        String currentAddress = remoteAddress;

        String[] forwardedAddresses = forwardedFor.split(",");

        for (int i = forwardedAddresses.length - 1; i >= 0; i--) {

            if (!trustedProxyMatcher.isTrusted(currentAddress, trustedProxies)) {
                break;
            }

            String candidate = forwardedAddresses[i].trim();

            if (!isValidIpAddress(candidate)) {
                break;
            }

            currentAddress = candidate;
        }

        return currentAddress;
    }

    private boolean isValidIpAddress(String address) {

        try {
            if (address == null || address.isBlank()) {
                return false;
            }

            /*
             * The matcher validates numeric IP representations.
             * An empty trusted list cannot match an address, so use
             * a direct numeric parsing check here.
             */
            if (!address.matches("[0-9a-fA-F:.]+")) {
                return false;
            }

            java.net.InetAddress.getByName(address);
            return true;

        } catch (Exception exception) {
            return false;
        }
    }

    /**
     * Resolves the authenticated user's identity.
     *
     * JWT subject is preferred. Authentication name is the fallback.
     */
    private String resolveUserIdentity() {

        Authentication authentication = currentAuthentication();

        if (authentication.getPrincipal() instanceof Jwt jwt) {

            String subject = jwt.getSubject();

            if (hasText(subject)) {
                return subject;
            }
        }

        String authenticationName = authentication.getName();

        if (hasText(authenticationName)) {
            return authenticationName;
        }

        throw identityNotFound("user");
    }

    /**
     * Resolves an OAuth client identity.
     *
     * Does not use Authentication.getName() as a fallback because
     * that value may represent a human user rather than a client.
     */
    private String resolveClientIdentity() {

        Authentication authentication = currentAuthentication();

        Object principal = authentication.getPrincipal();

        if (principal instanceof Jwt jwt) {

            String clientId = firstText(
                    jwt.getClaimAsString("client_id"),
                    jwt.getClaimAsString("azp")
            );

            if (hasText(clientId)) {
                return clientId;
            }
        }

        if (principal instanceof Map<?, ?> claims) {

            String clientId = firstText(
                    stringValue(claims.get("client_id")),
                    stringValue(claims.get("azp"))
            );

            if (hasText(clientId)) {
                return clientId;
            }
        }

        throw identityNotFound("client");
    }

    /**
     * Resolves a tenant identity from the authenticated JWT or
     * a Map-based principal.
     *
     * This implementation uses common claim names. If your project
     * has a different tenant claim name, add it here.
     */
    private String resolveTenantIdentity() {

        Authentication authentication = currentAuthentication();

        Object principal = authentication.getPrincipal();

        if (principal instanceof Jwt jwt) {

            String tenantId = firstText(
                    jwt.getClaimAsString("tenant_id"),
                    jwt.getClaimAsString("tenantId"),
                    jwt.getClaimAsString("tenant")
            );

            if (hasText(tenantId)) {
                return tenantId;
            }
        }

        if (principal instanceof Map<?, ?> claims) {

            String tenantId = firstText(
                    stringValue(claims.get("tenant_id")),
                    stringValue(claims.get("tenantId")),
                    stringValue(claims.get("tenant"))
            );

            if (hasText(tenantId)) {
                return tenantId;
            }
        }

        throw identityNotFound("tenant");
    }

    private Authentication currentAuthentication() {

        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RateLimitIdentityNotFoundException(
                    "No authenticated identity is available"
            );
        }

        return authentication;
    }

    private String firstText(String... values) {

        for (String value : values) {

            if (hasText(value)) {
                return value.trim();
            }
        }

        return null;
    }

    private String stringValue(Object value) {

        return value instanceof String string
                ? string
                : null;
    }

    private boolean hasText(String value) {

        return value != null && !value.isBlank();
    }

    private RateLimitIdentityNotFoundException identityNotFound(String type) {

        return new RateLimitIdentityNotFoundException(
                "Unable to resolve rate-limit identity for type: " + type
        );
    }
}