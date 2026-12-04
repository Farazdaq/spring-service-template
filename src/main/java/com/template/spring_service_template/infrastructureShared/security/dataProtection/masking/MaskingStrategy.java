
package com.template.spring_service_template.infrastructureShared.security.dataProtection.masking;

public enum MaskingStrategy {

    /**
     * Return the original value.
     */
    NONE,

    /**
     * Hide the entire value.
     */
    FULL,

    /**
     * Preserve a small portion of the value.
     */
    PARTIAL,

    /**
     * Preserve the domain and first character of an email.
     */
    EMAIL,

    /**
     * Preserve the final four digits of a phone number.
     */
    PHONE,

    /**
     * Preserve the final four digits of a card number.
     */
    CARD
}
