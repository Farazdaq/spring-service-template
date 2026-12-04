
package com.template.spring_service_template.infrastructureShared.security.facade;

import com.template.spring_service_template.infrastructureShared.security.Security;

import com.template.spring_service_template.infrastructureShared.security.authentication.AuthenticationMechanism;
import com.template.spring_service_template.infrastructureShared.security.authentication.principal.ClientPrincipal;
import com.template.spring_service_template.infrastructureShared.security.authentication.principal.CurrentUserProvider;
import com.template.spring_service_template.infrastructureShared.security.authentication.principal.PlatformPrincipal;
import com.template.spring_service_template.infrastructureShared.security.authentication.principal.UserPrincipal;

import com.template.spring_service_template.infrastructureShared.security.authorization.context.AuthorizationContext;
import com.template.spring_service_template.infrastructureShared.security.authorization.context.AuthorizationContextProvider;
import com.template.spring_service_template.infrastructureShared.security.authorization.evaluator.PlatformAuthorizationService;
import com.template.spring_service_template.infrastructureShared.security.authorization.tenant.TenantContext;
import com.template.spring_service_template.infrastructureShared.security.authorization.tenant.TenantContextProvider;

import com.template.spring_service_template.infrastructureShared.security.audit.event.SecurityAuditAction;
import com.template.spring_service_template.infrastructureShared.security.audit.event.SecurityAuditOutcome;
import com.template.spring_service_template.infrastructureShared.security.audit.service.SecurityAuditService;

import com.template.spring_service_template.infrastructureShared.security.dataProtection.classification.DataClassification;
import com.template.spring_service_template.infrastructureShared.security.dataProtection.encryption.SensitiveDataProtectionService;
import com.template.spring_service_template.infrastructureShared.security.dataProtection.masking.DataMaskingService;
import com.template.spring_service_template.infrastructureShared.security.dataProtection.masking.MaskingStrategy;

import org.springframework.beans.factory.ObjectProvider;

import java.util.Collection;
import java.util.Optional;

public class DefaultSecurity implements Security {

    private final CurrentUserProvider currentUserProvider;
    private final PlatformAuthorizationService authorizationService;
    private final AuthorizationContextProvider authorizationContextProvider;
    private final TenantContextProvider tenantContextProvider;
    private final DataMaskingService dataMaskingService;
    private final ObjectProvider<SensitiveDataProtectionService> sensitiveDataProtectionServiceProvider;
    private final SecurityAuditService securityAuditService;

    public DefaultSecurity(
            CurrentUserProvider currentUserProvider,
            PlatformAuthorizationService authorizationService,
            AuthorizationContextProvider authorizationContextProvider,
            TenantContextProvider tenantContextProvider,
            DataMaskingService dataMaskingService,
            ObjectProvider<SensitiveDataProtectionService> sensitiveDataProtectionServiceProvider,
            SecurityAuditService securityAuditService
    ) {
        this.currentUserProvider = currentUserProvider;
        this.authorizationService = authorizationService;
        this.authorizationContextProvider = authorizationContextProvider;
        this.tenantContextProvider = tenantContextProvider;
        this.dataMaskingService = dataMaskingService;
        this.sensitiveDataProtectionServiceProvider = sensitiveDataProtectionServiceProvider;
        this.securityAuditService = securityAuditService;
    }

    // --------------------------------------------------
    // Current Principal
    // --------------------------------------------------

    @Override
    public Optional<PlatformPrincipal> currentPrincipal() {
        return currentUserProvider.getCurrentPrincipal();
    }

    @Override
    public PlatformPrincipal requireCurrentPrincipal() {
        return currentUserProvider.requireCurrentPrincipal();
    }

    @Override
    public Optional<UserPrincipal> currentUser() {
        return currentUserProvider.getCurrentUser();
    }

    @Override
    public UserPrincipal requireCurrentUser() {
        return currentUserProvider.requireCurrentUser();
    }

    @Override
    public Optional<ClientPrincipal> currentClient() {
        return currentUserProvider.getCurrentClient();
    }

    @Override
    public ClientPrincipal requireCurrentClient() {
        return currentUserProvider.requireCurrentClient();
    }

    // --------------------------------------------------
    // Role-Based Access Control
    // --------------------------------------------------

    @Override
    public boolean isAuthenticated() {
        return authorizationService.isAuthenticated();
    }

    @Override
    public boolean hasRole(String role) {
        return authorizationService.hasRole(role);
    }

    @Override
    public boolean hasPermission(String permission) {
        return authorizationService.hasPermission(permission);
    }

    @Override
    public boolean hasAnyRole(Collection<String> roles) {
        return authorizationService.hasAnyRole(roles);
    }

    @Override
    public boolean hasAnyPermission(Collection<String> permissions) {
        return authorizationService.hasAnyPermission(permissions);
    }

    @Override
    public boolean hasAllPermissions(Collection<String> permissions) {
        return authorizationService.hasAllPermissions(permissions);
    }

    // --------------------------------------------------
    // Authorization Context / Tenant Context
    // --------------------------------------------------

    @Override
    public Optional<AuthorizationContext> authorizationContext() {
        return authorizationContextProvider.getCurrentAuthorizationContext();
    }

    @Override
    public Optional<TenantContext> tenantContext() {
        return tenantContextProvider.getCurrentTenantContext();
    }

    // --------------------------------------------------
    // Data Masking
    // --------------------------------------------------

    @Override
    public String mask(String value, MaskingStrategy strategy) {
        return dataMaskingService.mask(value, strategy);
    }

    @Override
    public String mask(String value, DataClassification classification) {
        return dataMaskingService.mask(value, classification);
    }

    // --------------------------------------------------
    // Sensitive Data Encryption
    // --------------------------------------------------

    @Override
    public String encryptSensitive(String plaintext) {
        SensitiveDataProtectionService service =
                sensitiveDataProtectionServiceProvider.getIfAvailable();

        if (service == null) {
            throw new IllegalStateException(
                    "Sensitive data encryption is not enabled."
            );
        }

        return service.encrypt(plaintext);
    }

    @Override
    public String decryptSensitive(String encryptedValue) {
        SensitiveDataProtectionService service =
                sensitiveDataProtectionServiceProvider.getIfAvailable();

        if (service == null) {
            throw new IllegalStateException(
                    "Sensitive data encryption is not enabled."
            );
        }

        return service.decrypt(encryptedValue);
    }

    // --------------------------------------------------
    // Security Audit
    // --------------------------------------------------

    @Override
    public void audit(
            SecurityAuditAction action,
            SecurityAuditOutcome outcome,
            String resourceType,
            String resourceId,
            String reasonCode
    ) {
        securityAuditService.record(
                action,
                outcome,
                resourceType,
                resourceId,
                reasonCode
        );
    }

    @Override
    public void audit(
            SecurityAuditAction action,
            SecurityAuditOutcome outcome,
            String subject,
            String tenantId,
            AuthenticationMechanism mechanism,
            String resourceType,
            String resourceId,
            String reasonCode
    ) {
        securityAuditService.record(
                action,
                outcome,
                subject,
                tenantId,
                mechanism,
                resourceType,
                resourceId,
                reasonCode
        );
    }
}
