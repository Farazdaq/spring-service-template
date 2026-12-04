
package com.template.spring_service_template.infrastructureShared.security.facade;

import com.template.spring_service_template.infrastructureShared.security.Security;

import com.template.spring_service_template.infrastructureShared.security.authorization.context.AuthorizationContextProvider;
import com.template.spring_service_template.infrastructureShared.security.authorization.tenant.TenantContextProvider;

import com.template.spring_service_template.infrastructureShared.security.authentication.principal.CurrentUserProvider;

import com.template.spring_service_template.infrastructureShared.security.authorization.evaluator.PlatformAuthorizationService;
import com.template.spring_service_template.infrastructureShared.security.dataProtection.masking.DataMaskingService;
import com.template.spring_service_template.infrastructureShared.security.audit.service.SecurityAuditService;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.beans.factory.ObjectProvider;

@Configuration(proxyBeanMethods = false)
public class SecurityFacadeConfiguration {

    @Bean
    @ConditionalOnMissingBean(AuthorizationContextProvider.class)
    public AuthorizationContextProvider authorizationContextProvider() {
        return new AuthorizationContextProvider();
    }

    @Bean
    @ConditionalOnMissingBean(TenantContextProvider.class)
    public TenantContextProvider tenantContextProvider(
            AuthorizationContextProvider authorizationContextProvider
    ) {
        return new TenantContextProvider(authorizationContextProvider);
    }

    @Bean
    @ConditionalOnMissingBean(Security.class)
    public Security security(
            CurrentUserProvider currentUserProvider,
            PlatformAuthorizationService authorizationService,
            AuthorizationContextProvider authorizationContextProvider,
            TenantContextProvider tenantContextProvider,
            DataMaskingService dataMaskingService,
            ObjectProvider<com.template.spring_service_template.infrastructureShared.security.dataProtection.encryption.SensitiveDataProtectionService>
                    sensitiveDataProtectionServiceProvider,
            SecurityAuditService auditService
    ) {

        return new DefaultSecurity(
                currentUserProvider,
                authorizationService,
                authorizationContextProvider,
                tenantContextProvider,
                dataMaskingService,
                sensitiveDataProtectionServiceProvider,
                auditService
        );
    }
}
