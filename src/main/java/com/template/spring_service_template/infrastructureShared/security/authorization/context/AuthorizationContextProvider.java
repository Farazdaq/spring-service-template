package com.template.spring_service_template.infrastructureShared.security.authorization.context;

import com.template.spring_service_template.infrastructureShared.security.authentication.principal.PlatformPrincipal;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class AuthorizationContextProvider {

    public Optional<AuthorizationContext> current() {

        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }

        if (!(authentication.getPrincipal() instanceof PlatformPrincipal principal)) {
            return Optional.empty();
        }

        var authorities = authentication.getAuthorities()
                .stream()
                .map(authority -> authority.getAuthority())
                .collect(Collectors.toUnmodifiableSet());

        return Optional.of(
                new AuthorizationContext(
                        principal.getSubject(),
                        principal.getTenantId(),
                        principal.getAuthenticationMechanism(),
                        authorities,
                        principal.isUser(),
                        principal.isClient(),
                        Map.of()
                )
        );
    }
}