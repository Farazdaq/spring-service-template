package com.template.spring_service_template.infrastructureShared.security.authorization;

import com.template.spring_service_template.infrastructureShared.security.authorization.evaluator.DefaultPlatformAuthorizationService;
import com.template.spring_service_template.infrastructureShared.security.authorization.evaluator.PlatformAuthorizationService;
import com.template.spring_service_template.infrastructureShared.security.authorization.policy.AuthorizationPolicy;
import com.template.spring_service_template.infrastructureShared.security.authorization.policy.DefaultAuthorizationPolicy;
import com.template.spring_service_template.infrastructureShared.security.authorization.tenant.TenantAccessEvaluator;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AuthorizationConfiguration {

    @Bean
    @ConditionalOnMissingBean(PlatformAuthorizationService.class)
    public PlatformAuthorizationService platformAuthorizationService() {
        return new DefaultPlatformAuthorizationService();
    }

    @Bean
    @ConditionalOnMissingBean(TenantAccessEvaluator.class)
    public TenantAccessEvaluator tenantAccessEvaluator() {
        return new TenantAccessEvaluator();
    }

    @Bean
    @ConditionalOnMissingBean(AuthorizationPolicy.class)
    public AuthorizationPolicy authorizationPolicy(
            TenantAccessEvaluator tenantAccessEvaluator
    ) {
        return new DefaultAuthorizationPolicy(
                tenantAccessEvaluator
        );
    }
}