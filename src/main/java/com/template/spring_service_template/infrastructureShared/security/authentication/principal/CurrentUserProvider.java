
package com.template.spring_service_template.infrastructureShared.security.authentication.principal;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class CurrentUserProvider {

    /**
     * Returns the current authenticated platform principal.
     *
     * Supports users and client applications.
     */
    public Optional<PlatformPrincipal> getCurrentPrincipal() {

        return getAuthentication()
                .map(Authentication::getPrincipal)
                .filter(PlatformPrincipal.class::isInstance)
                .map(PlatformPrincipal.class::cast);
    }

    /**
     * Returns the current principal or throws an exception
     * when no authenticated platform identity exists.
     */
    public PlatformPrincipal requireCurrentPrincipal() {

        return getCurrentPrincipal()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No authenticated platform principal exists."
                        )
                );
    }

    /**
     * Returns the current user only when the principal
     * represents a human user.
     */
    public Optional<UserPrincipal> getCurrentUser() {

        return getCurrentPrincipal()
                .filter(PlatformPrincipal::isUser)
                .filter(UserPrincipal.class::isInstance)
                .map(UserPrincipal.class::cast);
    }

    /**
     * Returns the current user or throws an exception.
     */
    public UserPrincipal requireCurrentUser() {

        return getCurrentUser()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "The current identity is not an authenticated user."
                        )
                );
    }

    /**
     * Returns the current client application.
     */
    public Optional<ClientPrincipal> getCurrentClient() {

        return getCurrentPrincipal()
                .filter(PlatformPrincipal::isClient)
                .filter(ClientPrincipal.class::isInstance)
                .map(ClientPrincipal.class::cast);
    }

    /**
     * Returns the current client or throws an exception.
     */
    public ClientPrincipal requireCurrentClient() {

        return getCurrentClient()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "The current identity is not an authenticated client."
                        )
                );
    }

    /**
     * Reads the Spring Security authentication context.
     */
    private Optional<Authentication> getAuthentication() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            return Optional.empty();
        }

        return Optional.of(authentication);
    }
}
