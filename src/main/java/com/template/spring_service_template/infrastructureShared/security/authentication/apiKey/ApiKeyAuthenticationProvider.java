package com.template.spring_service_template.infrastructureShared.security.authentication.apiKey;

import com.template.spring_service_template.infrastructureShared.security.authentication.principal.ClientPrincipal;

import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Set;
import java.util.stream.Collectors;

public class ApiKeyAuthenticationProvider
        implements AuthenticationProvider {

    private final ApiKeyValidator apiKeyValidator;

    public ApiKeyAuthenticationProvider(
            ApiKeyValidator apiKeyValidator
    ) {

        this.apiKeyValidator = apiKeyValidator;
    }

    @Override
    public Authentication authenticate(@NonNull Authentication authentication) {

        if (!(authentication instanceof ApiKeyAuthentication apiKeyAuthentication)) {

            throw new BadCredentialsException(
                    "Unsupported authentication type."
            );
        }

        Object credentials = apiKeyAuthentication.getCredentials();

        if (!(credentials instanceof String presentedApiKey)
                || presentedApiKey.isBlank()) {

            throw new BadCredentialsException(
                    "Invalid API key."
            );
        }

        ClientPrincipal principal =
                apiKeyValidator.validate(presentedApiKey);

        Set<GrantedAuthority> authorities =
                principal.getAuthorities()
                        .stream()
                        .map(SimpleGrantedAuthority::new)
                        .collect(Collectors.toUnmodifiableSet());

        return ApiKeyAuthentication.authenticated(
                principal,
                authorities
        );
    }

    @Override
    public boolean supports(@NonNull Class<?> authentication) {

        return ApiKeyAuthentication.class
                .isAssignableFrom(authentication);
    }
}