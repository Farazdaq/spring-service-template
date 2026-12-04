
package com.template.spring_service_template.infrastructureShared.security.dataProtection.classification;

public enum DataClassification {

    /**
     * Information intended for public access.
     */
    PUBLIC,

    /**
     * Internal business information.
     */
    INTERNAL,

    /**
     * Sensitive information that should have restricted visibility.
     */
    CONFIDENTIAL,

    /**
     * Highly sensitive information requiring strict protection.
     */
    RESTRICTED
}
