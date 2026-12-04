package com.template.spring_service_template.infrastructureShared.security.authentication.mtls;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;

public class MtlsAuthenticationProvider implements AuthenticationProvider {

    private final MtlsAuthenticationManager mtlsAuthenticationManager;

    public MtlsAuthenticationProvider(
            MtlsAuthenticationManager mtlsAuthenticationManager
    ) {
        this.mtlsAuthenticationManager = mtlsAuthenticationManager;
    }

    @Override
    public Authentication authenticate(Authentication authentication)
            throws AuthenticationException {

        if (!(authentication instanceof PreAuthenticatedAuthenticationToken)) {
            return null;
        }

        Object principal = authentication.getPrincipal();

        if (!(principal instanceof String fingerprint)
                || fingerprint.isBlank()) {

            throw new AuthenticationServiceException(
                    "Invalid client certificate fingerprint."
            );
        }

        return mtlsAuthenticationManager.authenticate(authentication);
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return PreAuthenticatedAuthenticationToken.class
                .isAssignableFrom(authentication);
    }
}