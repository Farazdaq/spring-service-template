
package com.template.spring_service_template.infrastructureShared.session.model;

import java.util.Objects;

/**
 * Identifies the authenticated principal associated with a session.
 *
 * This model does not contain authentication credentials.
 */
public record SessionPrincipal(

        String principalId,

        SessionPrincipalType principalType,

        String tenantId

) {

    public SessionPrincipal {

        Objects.requireNonNull(
                principalId,
                "Principal ID cannot be null"
        );

        Objects.requireNonNull(
                principalType,
                "Principal type cannot be null"
        );

        principalId = principalId.trim();

        if (principalId.isBlank()) {
            throw new IllegalArgumentException(
                    "Principal ID cannot be blank"
            );
        }

        if (tenantId != null) {
            tenantId = tenantId.trim();

            if (tenantId.isBlank()) {
                tenantId = null;
            }
        }
    }
}
