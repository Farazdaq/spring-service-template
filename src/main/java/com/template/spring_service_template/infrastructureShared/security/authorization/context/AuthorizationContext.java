package com.template.spring_service_template.infrastructureShared.security.authorization.context;

import com.template.spring_service_template.infrastructureShared.security.authentication.AuthenticationMechanism;

import java.util.Map;
import java.util.Set;

public record AuthorizationContext(
        String subject,
        String tenantId,
        AuthenticationMechanism authenticationMechanism,
        Set<String> authorities,
        boolean user,
        boolean client,
        Map<String, Object> attributes
) {
    public AuthorizationContext {
        authorities = authorities == null
                ? Set.of()
                : Set.copyOf(authorities);

        attributes = attributes == null
                ? Map.of()
                : Map.copyOf(attributes);
    }

    public boolean hasAuthority(String authority) {
        return authorities.contains(authority);
    }
}