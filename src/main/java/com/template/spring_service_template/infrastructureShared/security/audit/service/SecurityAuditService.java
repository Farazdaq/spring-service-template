
package com.template.spring_service_template.infrastructureShared.security.audit.service;

import com.template.spring_service_template.infrastructureShared.security.audit.event.SecurityAuditAction;
import com.template.spring_service_template.infrastructureShared.security.audit.event.SecurityAuditOutcome;

import com.template.spring_service_template.infrastructureShared.security.authentication.AuthenticationMechanism;

public interface SecurityAuditService {

    void record(
            SecurityAuditAction action,
            SecurityAuditOutcome outcome,
            String resourceType,
            String resourceId,
            String reasonCode
    );

    void record(
            SecurityAuditAction action,
            SecurityAuditOutcome outcome,
            String subject,
            String tenantId,
            AuthenticationMechanism mechanism,
            String resourceType,
            String resourceId,
            String reasonCode
    );
}
