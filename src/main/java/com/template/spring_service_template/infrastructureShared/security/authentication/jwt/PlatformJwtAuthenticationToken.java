package com.template.spring_service_template.infrastructureShared.security.authentication.jwt;

import com.template.spring_service_template.infrastructureShared.security.authentication.principal.PlatformPrincipal;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;

public class PlatformJwtAuthenticationToken
        extends AbstractAuthenticationToken {

    private final PlatformPrincipal principal;

    public PlatformJwtAuthenticationToken(
            PlatformPrincipal principal,
            Collection<? extends GrantedAuthority> authorities
    ) {

        super(authorities);

        this.principal = principal;

        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return null;
    }

    @Override
    public PlatformPrincipal getPrincipal() {
        return principal;
    }

    @Override
    public String getName() {
        return principal.getSubject();
    }
}