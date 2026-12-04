package com.template.spring_service_template.infrastructureShared.security.authorization.attribute;

import java.util.Map;

public record ResourceAttributes(
        String resourceType,
        String resourceId,
        String tenantId,
        String ownerId,
        String requiredPermission,
        boolean ownerOnly,
        Map<String, Object> attributes
) {

    public ResourceAttributes {

        if (resourceType == null || resourceType.isBlank()) {
            throw new IllegalArgumentException(
                    "Resource type cannot be blank."
            );
        }

        if (resourceId == null || resourceId.isBlank()) {
            throw new IllegalArgumentException(
                    "Resource ID cannot be blank."
            );
        }

        attributes = attributes == null
                ? Map.of()
                : Map.copyOf(attributes);
    }
}