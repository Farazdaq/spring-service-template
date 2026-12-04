
package com.template.spring_service_template.infrastructureShared.security.authentication.mtls;

import com.template.spring_service_template.infrastructureShared.security.authentication.AuthenticationMechanism;
import com.template.spring_service_template.infrastructureShared.security.authentication.principal.ClientPrincipal;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;

import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.stream.Collectors;

public class MtlsAuthenticationManager implements AuthenticationManager {

    private final MtlsClientIdentityStore identityStore;
    private final Clock clock;

    public MtlsAuthenticationManager(
            MtlsClientIdentityStore identityStore,
            Clock clock
    ) {
        this.identityStore = identityStore;
        this.clock = clock;
    }

    @Override
    public Authentication authenticate(Authentication authentication) {

        if (!(authentication instanceof PreAuthenticatedAuthenticationToken)) {
            throw new BadCredentialsException("Invalid client certificate.");
        }

        Object principal = authentication.getPrincipal();
        Object credentials = authentication.getCredentials();

        if (!(principal instanceof String fingerprint)
                || !(credentials instanceof X509Certificate certificate)) {
            throw new BadCredentialsException("Invalid client certificate.");
        }

        try {
            certificate.checkValidity(Date.from(clock.instant()));
        } catch (CertificateException exception) {
            throw new BadCredentialsException("Invalid client certificate.");
        }

        String actualFingerprint =
                MtlsCertificateFingerprint.sha256(certificate);

        if (!actualFingerprint.equalsIgnoreCase(fingerprint)) {
            throw new BadCredentialsException("Invalid client certificate.");
        }

        Instant now = clock.instant();

        MtlsClientIdentity identity = identityStore
                .findByCertificateFingerprint(actualFingerprint)
                .filter(registered -> registered.isUsable(now))
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid client certificate.")
                );

        ClientPrincipal clientPrincipal = new ClientPrincipal(
                "client:" + identity.clientId(),
                identity.clientId(),
                identity.displayName(),
                identity.tenantId(),
                identity.scopes(),
                AuthenticationMechanism.MTLS,
                now
        );

        var authorities = clientPrincipal.getAuthorities()
                .stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toUnmodifiableSet());

        return UsernamePasswordAuthenticationToken.authenticated(
                clientPrincipal,
                null,
                authorities
        );
    }
}
