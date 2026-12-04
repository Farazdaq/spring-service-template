package com.template.spring_service_template.infrastructureShared.security.token;

import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record TokenClaims(

        // Token identification
        String tokenId,

        // Token issuer and recipients
        String issuer,
        Set<String> audiences,

        // Authenticated identity
        String subject,
        String principalType,
        String displayName,
        String tenantId,
        String clientId,

        // Authorization information
        Set<String> roles,
        Set<String> permissions,
        Set<String> scopes,

        // Token classification
        TokenType tokenType,

        // Token lifecycle
        Instant issuedAt,
        Instant notBefore,
        Instant expiresAt,
        Instant authenticatedAt

) {

    public TokenClaims {

        audiences = immutableCopy(audiences);
        roles = immutableCopy(roles);
        permissions = immutableCopy(permissions);
        scopes = immutableCopy(scopes);
    }

    /**
     * Converts a Spring Security Jwt into the platform's
     * structured token claims representation.
     */
    public static TokenClaims from(Jwt jwt) {

        return new TokenClaims(

                // Token identification
                jwt.getId(),

                // Issuer and audience
                jwt.getIssuer() != null
                        ? jwt.getIssuer().toString()
                        : null,

                immutableCopy(jwt.getAudience()),

                // Identity
                jwt.getSubject(),

                jwt.getClaimAsString("principal_type"),

                jwt.getClaimAsString("name"),

                jwt.getClaimAsString("tenant_id"),

                jwt.getClaimAsString("client_id"),

                // Authorization
                readSet(jwt.getClaim("roles")),

                readSet(jwt.getClaim("permissions")),

                readScopes(jwt),

                // Token type
                readTokenType(jwt),

                // Lifecycle
                jwt.getIssuedAt(),

                jwt.getNotBefore(),

                jwt.getExpiresAt(),

                readInstant(jwt.getClaim("auth_time"))
        );
    }

    /**
     * Reads collection-based claims such as roles and permissions.
     */
    private static Set<String> readSet(Object value) {

        if (value instanceof Collection<?> collection) {

            Set<String> result = new LinkedHashSet<>();

            for (Object item : collection) {

                if (item instanceof String string
                        && !string.isBlank()) {

                    result.add(string);
                }
            }

            return immutableCopy(result);
        }

        if (value instanceof String string && !string.isBlank()) {

            return Set.of(string);
        }

        return Set.of();
    }

    /**
     * Supports both common OAuth2 scope representations:
     *
     * scope: "PRODUCT_READ ORDER_CREATE"
     *
     * scp: ["PRODUCT_READ", "ORDER_CREATE"]
     */
    private static Set<String> readScopes(Jwt jwt) {

        Object scope = jwt.getClaim("scope");

        if (scope instanceof String scopeString) {

            if (scopeString.isBlank()) {
                return Set.of();
            }

            return immutableCopy(
                    List.of(scopeString.trim().split("\\s+"))
            );
        }

        if (scope instanceof Collection<?>) {
            return readSet(scope);
        }

        Object scp = jwt.getClaim("scp");

        return readSet(scp);
    }

    /**
     * Supports auth_time represented as an Instant,
     * Date, or NumericDate (seconds since Unix epoch).
     */
    private static Instant readInstant(Object value) {

        if (value instanceof Instant instant) {
            return instant;
        }

        if (value instanceof Number number) {
            return Instant.ofEpochSecond(number.longValue());
        }

        if (value instanceof java.util.Date date) {
            return date.toInstant();
        }

        return null;
    }

    /**
     * Identifies the intended purpose of the token.
     */
    private static TokenType readTokenType(Jwt jwt) {

        String value = jwt.getClaimAsString("token_use");

        if (value == null || value.isBlank()) {
            value = jwt.getClaimAsString("token_type");
        }

        if (value == null || value.isBlank()) return TokenType.UNSPECIFIED;

        return switch (value.toLowerCase()) {

            case "access" -> TokenType.ACCESS;

            case "id" -> TokenType.ID;

            case "refresh" -> TokenType.REFRESH;

            default -> TokenType.UNSPECIFIED;
        };
    }

    /**
     * Creates an immutable defensive copy.
     */
    private static Set<String> immutableCopy(
            Collection<String> values
    ) {

        if (values == null || values.isEmpty()) {
            return Set.of();
        }

        return Set.copyOf(new LinkedHashSet<>(values));
    }
}