
package com.template.spring_service_template.infrastructureShared.security.authentication.principal;

import com.template.spring_service_template.infrastructureShared.security.authentication.AuthenticationMechanism;

import java.util.Set;

public interface PlatformPrincipal {

    /**
     * Unique identity identifier.
     *
     * For users: user ID.
     * For clients: client ID.
     */
    String getSubject();

    /**
     * Human-readable identity name.
     */
    String getDisplayName();

    /**
     * Tenant associated with this identity.
     */
    String getTenantId();

    /**
     * Authentication mechanism used.
     */
    AuthenticationMechanism getAuthenticationMechanism();

    /**
     * Authorities granted to this identity.
     *
     * Examples:
     * USER_READ
     * USER_WRITE
     * ORDER_READ
     */
    Set<String> getAuthorities();

    /**
     * Identifies whether this principal represents a human user.
     */
    default boolean isUser() {
        return false;
    }

    /**
     * Identifies whether this principal represents an application/client.
     */
    default boolean isClient() {
        return false;
    }
}
