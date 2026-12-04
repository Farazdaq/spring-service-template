
package com.template.spring_service_template.infrastructureShared.security.authentication.principal;

import com.template.spring_service_template.infrastructureShared.security.authentication.AuthenticationMechanism;

import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public record UserPrincipal(

        String subject,

        String displayName,

        String tenantId,

        Set<String> roles,

        Set<String> permissions,

        AuthenticationMechanism authenticationMechanism,

        Instant authenticatedAt

) implements PlatformPrincipal {

    public UserPrincipal {

        Objects.requireNonNull(subject, "subject must not be null");
        Objects.requireNonNull(authenticationMechanism,
                "authenticationMechanism must not be null");

        roles = immutableCopy(roles);
        permissions = immutableCopy(permissions);
    }

    private static Set<String> immutableCopy(Set<String> values) {

        if (values == null) {
            return Set.of();
        }

        return Collections.unmodifiableSet(new HashSet<>(values));
    }

    @Override
    public Set<String> getAuthorities() {

        Set<String> authorities = new HashSet<>();

        roles.forEach(role ->
                authorities.add("ROLE_" + role)
        );

        authorities.addAll(permissions);

        return Collections.unmodifiableSet(authorities);
    }

    @Override
    public boolean isUser() {
        return true;
    }

    @Override
    public String getSubject() {
        return subject;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getTenantId() {
        return tenantId;
    }

    @Override
    public AuthenticationMechanism getAuthenticationMechanism() {
        return authenticationMechanism;
    }
}
