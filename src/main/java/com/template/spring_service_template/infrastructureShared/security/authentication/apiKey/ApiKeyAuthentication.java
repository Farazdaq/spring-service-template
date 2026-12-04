package com.template.spring_service_template.infrastructureShared.security.authentication.apiKey;

import com.template.spring_service_template.infrastructureShared.security.authentication.principal.ClientPrincipal;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;
import java.util.List;

public class ApiKeyAuthentication extends AbstractAuthenticationToken {

    private final Object principal;

    private Object credentials;

    /**
     * Creates an unauthenticated request containing the presented API key.
     */
    public ApiKeyAuthentication(String presentedApiKey) {

        super(List.of());

        this.principal = "api-key";

        this.credentials = presentedApiKey;

        super.setAuthenticated(false);
    }

    /**
     * Creates an authenticated API key identity.
     */
    private ApiKeyAuthentication(
            ClientPrincipal principal,
            Collection<? extends GrantedAuthority> authorities
    ) {

        super(authorities);

        this.principal = principal;

        this.credentials = null;

        super.setAuthenticated(true);
    }

    public static ApiKeyAuthentication authenticated(
            ClientPrincipal principal,
            Collection<? extends GrantedAuthority> authorities
    ) {

        return new ApiKeyAuthentication(
                principal,
                authorities
        );
    }

    @Override
    public Object getPrincipal() {
        return principal;
    }

    @Override
    public Object getCredentials() {
        return credentials;
    }

    @Override
    public void setAuthenticated(boolean authenticated) {

        if (authenticated) {

            throw new IllegalArgumentException(
                    "Use the authenticated factory method."
            );
        }

        super.setAuthenticated(false);
    }

    @Override
    public String getName() {

        if (principal instanceof ClientPrincipal client) {
            return client.getSubject();
        }

        return "api-key";
    }

    @Override
    public void eraseCredentials() {

        credentials = null;

        super.eraseCredentials();
    }
}