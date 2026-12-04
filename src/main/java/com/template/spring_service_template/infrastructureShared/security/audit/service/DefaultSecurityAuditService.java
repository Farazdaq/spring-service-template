
package com.template.spring_service_template.infrastructureShared.security.audit.service;

import com.template.spring_service_template.infrastructureShared.security.audit.event.SecurityAuditAction;
import com.template.spring_service_template.infrastructureShared.security.audit.event.SecurityAuditEvent;
import com.template.spring_service_template.infrastructureShared.security.audit.event.SecurityAuditOutcome;
import com.template.spring_service_template.infrastructureShared.security.authentication.AuthenticationMechanism;
import com.template.spring_service_template.infrastructureShared.security.authentication.principal.PlatformPrincipal;

import org.slf4j.MDC;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class DefaultSecurityAuditService implements SecurityAuditService {

    private final ApplicationEventPublisher eventPublisher;

    public DefaultSecurityAuditService(
            ApplicationEventPublisher eventPublisher
    ) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void record(
            SecurityAuditAction action,
            SecurityAuditOutcome outcome,
            String resourceType,
            String resourceId,
            String reasonCode
    ) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String subject = null;
        String tenantId = null;
        AuthenticationMechanism mechanism = null;

        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)
                && authentication.getPrincipal() instanceof PlatformPrincipal principal) {

            subject = principal.getSubject();
            tenantId = principal.getTenantId();
            mechanism = principal.getAuthenticationMechanism();
        }

        record(
                action,
                outcome,
                subject,
                tenantId,
                mechanism,
                resourceType,
                resourceId,
                reasonCode
        );
    }

    @Override
    public void record(
            SecurityAuditAction action,
            SecurityAuditOutcome outcome,
            String subject,
            String tenantId,
            AuthenticationMechanism mechanism,
            String resourceType,
            String resourceId,
            String reasonCode
    ) {

        SecurityAuditEvent event = new SecurityAuditEvent(
                null,
                null,
                action,
                outcome,
                subject,
                tenantId,
                mechanism,
                resourceType,
                resourceId,
                reasonCode,
                MDC.get("requestId"),
                MDC.get("correlationId")
        );

        eventPublisher.publishEvent(event);
    }
}
