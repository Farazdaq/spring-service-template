
package com.template.spring_service_template.infrastructureShared.session.model;

/**
 * Represents the lifecycle status of an authenticated session.
 */
public enum SessionStatus {

    /**
     * The session is valid and can be used.
     */
    ACTIVE,

    /**
     * The session has passed its expiration deadline.
     */
    EXPIRED,

    /**
     * The session has been explicitly invalidated.
     */
    REVOKED
}
