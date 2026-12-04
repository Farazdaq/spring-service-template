package com.template.spring_service_template.infrastructureShared.security.authorization.tenant;

import com.template.spring_service_template.infrastructureShared.security.authorization.context.AuthorizationContextProvider;

import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class TenantContextProvider {

    private final AuthorizationContextProvider authorizationContextProvider;

    public TenantContextProvider(
            AuthorizationContextProvider authorizationContextProvider
    ) {
        this.authorizationContextProvider = authorizationContextProvider;
    }

    public Optional<TenantContext> current() {

        return authorizationContextProvider.current()
                .filter(context ->
                        context.tenantId() != null
                                && !context.tenantId().isBlank()
                )
                .map(context ->
                        new TenantContext(
                                context.tenantId(),
                                context.subject()
                        )
                );
    }
}