package com.template.spring_service_template.infrastructureShared.security.authorization.tenant;

public record TenantContext(
        String tenantId,
        String subject
) {
}