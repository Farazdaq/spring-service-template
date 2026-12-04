package com.template.spring_service_template.infrastructureShared.security.authorization.attribute;

import com.template.spring_service_template.infrastructureShared.security.authorization.context.AuthorizationContext;

public final class ResourceOwnership {

    private ResourceOwnership() {
    }

    public static boolean isOwner(
            AuthorizationContext context,
            ResourceAttributes resource
    ) {

        if (context == null || resource == null) {
            return false;
        }

        if (context.subject() == null || resource.ownerId() == null) {
            return false;
        }

        return context.subject().equals(resource.ownerId());
    }
}