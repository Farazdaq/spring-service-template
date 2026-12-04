
package com.template.spring_service_template.infrastructureShared.security.authentication.principal;

import com.template.spring_service_template.infrastructureShared.security.authentication.AuthenticationMechanism;

import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public record ClientPrincipal(

        String subject,

        String clientId,

        String displayName,

        String tenantId,

        Set<String> scopes,

        AuthenticationMechanism authenticationMechanism,

        Instant authenticatedAt

) implements PlatformPrincipal {

    public ClientPrincipal {

        Objects.requireNonNull(subject, "subject must not be null");
        Objects.requireNonNull(clientId, "clientId must not be null");

        Objects.requireNonNull(authenticationMechanism,
                "authenticationMechanism must not be null");

        scopes = immutableCopy(scopes);
    }

    private static Set<String> immutableCopy(Set<String> values) {

        if (values == null) {
            return Set.of();
        }

        return Collections.unmodifiableSet(new HashSet<>(values));
    }

    @Override
    public String getSubject() {
        return "";
    }

    @Override
    public String getDisplayName() {
        return "";
    }

    @Override
    public String getTenantId() {
        return "";
    }

    @Override
    public AuthenticationMechanism getAuthenticationMechanism() {
        return null;
    }

    @Override
    public Set<String> getAuthorities() {

        return scopes.stream()
                .map(scope -> "SCOPE_" + scope)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean isClient() {
        return true;
    }
}
