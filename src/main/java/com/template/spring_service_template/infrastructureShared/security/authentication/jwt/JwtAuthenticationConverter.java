package com.template.spring_service_template.infrastructureShared.security.authentication.jwt;

import com.template.spring_service_template.infrastructureShared.security.authentication.AuthenticationMechanism;

import com.template.spring_service_template.infrastructureShared.security.authentication.principal.ClientPrincipal;
import com.template.spring_service_template.infrastructureShared.security.authentication.principal.PlatformPrincipal;
import com.template.spring_service_template.infrastructureShared.security.authentication.principal.UserPrincipal;

import com.template.spring_service_template.infrastructureShared.security.token.TokenClaims;

import org.springframework.core.convert.converter.Converter;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Set;
import java.util.stream.Collectors;

public class JwtAuthenticationConverter
        implements Converter<Jwt, PlatformJwtAuthenticationToken> {

    @Override
    public PlatformJwtAuthenticationToken convert(Jwt jwt) {

        TokenClaims claims = TokenClaims.from(jwt);

        PlatformPrincipal principal = createPrincipal(claims);

        Set<GrantedAuthority> authorities =
                principal.getAuthorities()
                        .stream()
                        .map(SimpleGrantedAuthority::new)
                        .collect(Collectors.toUnmodifiableSet());

        return new PlatformJwtAuthenticationToken(
                principal,
                authorities
        );
    }

    private PlatformPrincipal createPrincipal(TokenClaims claims) {

        if ("user".equalsIgnoreCase(claims.principalType())) {

            return new UserPrincipal(
                    claims.subject(),
                    claims.displayName(),
                    claims.tenantId(),
                    claims.roles(),
                    claims.permissions(),
                    AuthenticationMechanism.JWT,
                    claims.authenticatedAt()
            );
        }

        if ("client".equalsIgnoreCase(claims.principalType())) {

            return new ClientPrincipal(
                    claims.subject(),
                    claims.clientId(),
                    claims.displayName(),
                    claims.tenantId(),
                    claims.scopes(),
                    AuthenticationMechanism.JWT,
                    claims.authenticatedAt()
            );
        }

        throw invalidToken(
                "Unsupported JWT principal type."
        );
    }

    private OAuth2AuthenticationException invalidToken(
            String description
    ) {

        return new OAuth2AuthenticationException(
                new OAuth2Error(
                        "invalid_token",
                        description,
                        null
                )
        );
    }
}