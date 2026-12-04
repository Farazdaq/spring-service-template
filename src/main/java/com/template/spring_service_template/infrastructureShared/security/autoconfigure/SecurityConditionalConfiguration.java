package com.template.spring_service_template.infrastructureShared.security.autoconfigure;

import com.template.spring_service_template.infrastructureShared.security.audit.SecurityAuditConfiguration;
import com.template.spring_service_template.infrastructureShared.security.authentication.jwt.JwtSecurityConfiguration;
import com.template.spring_service_template.infrastructureShared.security.authentication.mtls.MtlsSecurityConfiguration;
import com.template.spring_service_template.infrastructureShared.security.config.SecurityConfiguration;
import com.template.spring_service_template.infrastructureShared.security.config.SecurityFilterChainConfiguration;
import com.template.spring_service_template.infrastructureShared.security.config.SecurityHeadersConfiguration;
import com.template.spring_service_template.infrastructureShared.security.config.CorsConfiguration;
import com.template.spring_service_template.infrastructureShared.security.authentication.apiKey.ApiKeySecurityConfiguration;
import com.template.spring_service_template.infrastructureShared.security.authorization.AuthorizationConfiguration;
import com.template.spring_service_template.infrastructureShared.security.cryptography.CryptographyConfiguration;

import com.template.spring_service_template.infrastructureShared.security.dataProtection.DataProtectionConfiguration;
import com.template.spring_service_template.infrastructureShared.security.handler.SecurityHandlerConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(
        prefix = "platform.security",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
@Import({
        SecurityConfiguration.class,
        SecurityFilterChainConfiguration.class,
        SecurityHeadersConfiguration.class,
        CorsConfiguration.class,
        JwtSecurityConfiguration.class,
        ApiKeySecurityConfiguration.class,
        MtlsSecurityConfiguration.class,
        AuthorizationConfiguration.class,
        CryptographyConfiguration.class,
        DataProtectionConfiguration.class,
        SecurityAuditConfiguration.class,
        SecurityHandlerConfiguration.class
})
public class SecurityConditionalConfiguration {
}