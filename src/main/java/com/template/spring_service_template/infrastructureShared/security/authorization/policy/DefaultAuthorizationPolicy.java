package com.template.spring_service_template.infrastructureShared.security.authorization.policy;

import com.template.spring_service_template.infrastructureShared.security.authorization.attribute.ResourceAttributes;
import com.template.spring_service_template.infrastructureShared.security.authorization.attribute.ResourceOwnership;
import com.template.spring_service_template.infrastructureShared.security.authorization.context.AuthorizationContext;
import com.template.spring_service_template.infrastructureShared.security.authorization.permission.PermissionAuthority;
import com.template.spring_service_template.infrastructureShared.security.authorization.tenant.TenantAccessEvaluator;

public class DefaultAuthorizationPolicy implements AuthorizationPolicy {

    private final TenantAccessEvaluator tenantAccessEvaluator;

    public DefaultAuthorizationPolicy(
            TenantAccessEvaluator tenantAccessEvaluator
    ) {
        this.tenantAccessEvaluator = tenantAccessEvaluator;
    }

    @Override
    public PolicyDecision evaluate(
            AuthorizationContext context,
            ResourceAttributes resource
    ) {

        // 1. Require an authenticated platform principal.
        if (context == null || context.subject() == null
                || context.subject().isBlank()) {
            return PolicyDecision.deny("UNAUTHENTICATED");
        }

        // 2. Require a valid resource.
        if (resource == null) {
            return PolicyDecision.deny("INVALID_RESOURCE");
        }

        // 3. Enforce tenant isolation.
        if (!tenantAccessEvaluator.canAccess(
                context,
                resource.tenantId()
        )) {
            return PolicyDecision.deny("TENANT_MISMATCH");
        }

        // 4. Require the resource's declared permission.
        if (resource.requiredPermission() == null
                || resource.requiredPermission().isBlank()) {
            return PolicyDecision.deny("PERMISSION_NOT_DEFINED");
        }

        String requiredPermission;

        try {
            requiredPermission = PermissionAuthority.from(
                    resource.requiredPermission()
            );
        } catch (IllegalArgumentException exception) {
            return PolicyDecision.deny("INVALID_PERMISSION");
        }

        if (!context.hasAuthority(requiredPermission)) {
            return PolicyDecision.deny("PERMISSION_DENIED");
        }

        // 5. Enforce ownership when required.
        if (resource.ownerOnly()
                && !ResourceOwnership.isOwner(context, resource)) {
            return PolicyDecision.deny(
                    "RESOURCE_OWNERSHIP_REQUIRED"
            );
        }

        return PolicyDecision.allow();
    }
}