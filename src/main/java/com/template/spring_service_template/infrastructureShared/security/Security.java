
package com.template.spring_service_template.infrastructureShared.security;

import com.template.spring_service_template.infrastructureShared.security.authentication.principal.PlatformPrincipal;
import com.template.spring_service_template.infrastructureShared.security.authentication.principal.UserPrincipal;
import com.template.spring_service_template.infrastructureShared.security.authentication.principal.ClientPrincipal;
import com.template.spring_service_template.infrastructureShared.security.authentication.AuthenticationMechanism;

import com.template.spring_service_template.infrastructureShared.security.authorization.context.AuthorizationContext;
import com.template.spring_service_template.infrastructureShared.security.authorization.tenant.TenantContext;

import com.template.spring_service_template.infrastructureShared.security.dataProtection.classification.DataClassification;
import com.template.spring_service_template.infrastructureShared.security.dataProtection.masking.MaskingStrategy;

import com.template.spring_service_template.infrastructureShared.security.audit.event.SecurityAuditAction;
import com.template.spring_service_template.infrastructureShared.security.audit.event.SecurityAuditOutcome;

import java.util.Collection;
import java.util.Optional;

public interface Security {

    // Current identity

    Optional<PlatformPrincipal> currentPrincipal();

    PlatformPrincipal requireCurrentPrincipal();

    Optional<UserPrincipal> currentUser();

    UserPrincipal requireCurrentUser();

    Optional<ClientPrincipal> currentClient();

    ClientPrincipal requireCurrentClient();


    // Authorization

    boolean isAuthenticated();

    boolean hasRole(String role);

    boolean hasPermission(String permission);

    boolean hasAnyRole(Collection<String> roles);

    boolean hasAnyPermission(Collection<String> permissions);

    boolean hasAllPermissions(Collection<String> permissions);


    // Authorization and tenant context

    Optional<AuthorizationContext> authorizationContext();

    Optional<TenantContext> tenantContext();


    // Data masking

    String mask(String value, MaskingStrategy strategy);

    String mask(String value, DataClassification classification);


    // Sensitive data encryption

    String encryptSensitive(String plaintext);

    String decryptSensitive(String encryptedValue);


    // Security audit

    void audit(
            SecurityAuditAction action,
            SecurityAuditOutcome outcome,
            String resourceType,
            String resourceId,
            String reasonCode
    );

    void audit(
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
