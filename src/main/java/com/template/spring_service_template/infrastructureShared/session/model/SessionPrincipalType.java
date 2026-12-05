
package com.template.spring_service_template.infrastructureShared.session.model;

/**
 * Identifies the type of principal that owns a session.
 */
public enum SessionPrincipalType {

    /**
     * A human user authenticated through the application.
     */
    USER,

    /**
     * An external application or API client.
     */
    CLIENT,

    /**
     * A non-human account used for service-to-service operations.
     */
    SERVICE_ACCOUNT
}
