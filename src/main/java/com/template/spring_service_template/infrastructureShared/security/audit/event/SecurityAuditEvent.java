
package com.template.spring_service_template.infrastructureShared.security.audit.event;

import com.template.spring_service_template.infrastructureShared.security.authentication.AuthenticationMechanism;

import java.time.Instant;
import java.util.UUID;

public record SecurityAuditEvent(

        String eventId,

        Instant occurredAt,

        SecurityAuditAction action,

        SecurityAuditOutcome outcome,

        String subject,

        String tenantId,

        AuthenticationMechanism authenticationMechanism,

        String resourceType,

        String resourceId,

        String reasonCode,

        String requestId,

        String correlationId

) {

    public SecurityAuditEvent {

        eventId = eventId == null || eventId.isBlank()
                ? UUID.randomUUID().toString()
                : sanitize(eventId, 100);

        occurredAt = occurredAt == null
                ? Instant.now()
                : occurredAt;

        if (action == null) {
            throw new IllegalArgumentException(
                    "Audit action must not be null."
            );
        }

        if (outcome == null) {
            throw new IllegalArgumentException(
                    "Audit outcome must not be null."
            );
        }

        subject = sanitize(subject, 200);
        tenantId = sanitize(tenantId, 150);
        resourceType = sanitize(resourceType, 150);
        resourceId = sanitize(resourceId, 200);
        reasonCode = sanitize(reasonCode, 150);
        requestId = sanitize(requestId, 150);
        correlationId = sanitize(correlationId, 150);
    }

    private static String sanitize(String value, int maxLength) {

        if (value == null || value.isBlank()) {
            return null;
        }

        String sanitized = value
                .replace('\n', '_')
                .replace('\r', '_')
                .replace('\t', '_');

        return sanitized.length() > maxLength
                ? sanitized.substring(0, maxLength)
                : sanitized;
    }
}
