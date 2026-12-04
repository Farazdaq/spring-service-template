
package com.template.spring_service_template.infrastructureShared.security.audit.event;

public enum SecurityAuditAction {

    AUTHENTICATION,
    TOKEN_VALIDATION,
    API_KEY_AUTHENTICATION,
    MTLS_AUTHENTICATION,

    AUTHORIZATION,
    SENSITIVE_DATA_ACCESS,

    CREDENTIAL_CHANGE,
    API_KEY_CREATED,
    API_KEY_REVOKED,

    SECURITY_CONFIGURATION_CHANGE
}
