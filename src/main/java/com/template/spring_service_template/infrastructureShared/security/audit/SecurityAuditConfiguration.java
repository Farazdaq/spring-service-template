
package com.template.spring_service_template.infrastructureShared.security.audit;

import com.template.spring_service_template.infrastructureShared.security.audit.listener.SecurityAuditEventListener;
import com.template.spring_service_template.infrastructureShared.security.audit.service.DefaultSecurityAuditService;
import com.template.spring_service_template.infrastructureShared.security.audit.service.SecurityAuditService;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class SecurityAuditConfiguration {

    @Bean
    @ConditionalOnMissingBean(SecurityAuditService.class)
    public SecurityAuditService securityAuditService(
            ApplicationEventPublisher eventPublisher
    ) {
        return new DefaultSecurityAuditService(eventPublisher);
    }

    @Bean
    @ConditionalOnMissingBean(SecurityAuditEventListener.class)
    public SecurityAuditEventListener securityAuditEventListener() {
        return new SecurityAuditEventListener();
    }
}
