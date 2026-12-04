
package com.template.spring_service_template.infrastructureShared.security.audit.listener;

import com.template.spring_service_template.infrastructureShared.security.audit.event.SecurityAuditEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.context.event.EventListener;

public class SecurityAuditEventListener {

    private static final Logger auditLogger =
            LoggerFactory.getLogger("SECURITY_AUDIT");

    @EventListener
    public void handle(SecurityAuditEvent event) {

        auditLogger.info(
                "eventId={} occurredAt={} action={} outcome={} " +
                        "subject={} tenantId={} mechanism={} " +
                        "resourceType={} resourceId={} reasonCode={} " +
                        "requestId={} correlationId={}",

                event.eventId(),
                event.occurredAt(),
                event.action(),
                event.outcome(),
                event.subject(),
                event.tenantId(),
                event.authenticationMechanism(),
                event.resourceType(),
                event.resourceId(),
                event.reasonCode(),
                event.requestId(),
                event.correlationId()
        );
    }
}
