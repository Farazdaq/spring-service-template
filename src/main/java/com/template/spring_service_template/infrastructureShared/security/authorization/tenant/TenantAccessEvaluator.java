package com.template.spring_service_template.infrastructureShared.security.authorization.tenant;

import com.template.spring_service_template.infrastructureShared.security.authorization.context.AuthorizationContext;

public class TenantAccessEvaluator {

    public boolean canAccess(
            AuthorizationContext context,
            String resourceTenantId
    ) {

        if (context == null
                || context.tenantId() == null
                || context.tenantId().isBlank()
                || resourceTenantId == null
                || resourceTenantId.isBlank()) {
            return false;
        }

        return context.tenantId().equals(resourceTenantId);
    }
}