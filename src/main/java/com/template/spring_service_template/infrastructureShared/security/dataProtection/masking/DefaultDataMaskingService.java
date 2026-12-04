
package com.template.spring_service_template.infrastructureShared.security.dataProtection.masking;

import com.template.spring_service_template.infrastructureShared.security.dataProtection.classification.DataClassification;

public class DefaultDataMaskingService implements DataMaskingService {

    @Override
    public String mask(String value, MaskingStrategy strategy) {

        if (value == null || value.isEmpty()) {
            return value;
        }

        if (strategy == null) {
            throw new IllegalArgumentException(
                    "Masking strategy must not be null."
            );
        }

        return switch (strategy) {

            case NONE -> value;

            case FULL -> "*".repeat(value.length());

            case PARTIAL -> maskPartial(value);

            case EMAIL -> maskEmail(value);

            case PHONE -> maskLastDigits(value, 4);

            case CARD -> maskLastDigits(value, 4);
        };
    }

    @Override
    public String mask(
            String value,
            DataClassification classification
    ) {

        if (classification == null) {
            throw new IllegalArgumentException(
                    "Data classification must not be null."
            );
        }

        MaskingStrategy strategy = switch (classification) {

            case PUBLIC -> MaskingStrategy.NONE;

            case INTERNAL -> MaskingStrategy.PARTIAL;

            case CONFIDENTIAL -> MaskingStrategy.PARTIAL;

            case RESTRICTED -> MaskingStrategy.FULL;
        };

        return mask(value, strategy);
    }

    private String maskPartial(String value) {

        if (value.length() <= 2) {
            return "*".repeat(value.length());
        }

        return value.charAt(0)
                + "*".repeat(value.length() - 2)
                + value.charAt(value.length() - 1);
    }

    private String maskEmail(String email) {

        int separator = email.indexOf('@');

        if (separator <= 0 || separator == email.length() - 1) {
            return maskPartial(email);
        }

        String localPart = email.substring(0, separator);
        String domain = email.substring(separator);

        if (localPart.length() == 1) {
            return "*" + domain;
        }

        return localPart.charAt(0)
                + "*".repeat(localPart.length() - 1)
                + domain;
    }

    private String maskLastDigits(String value, int visibleDigits) {

        String digits = value.replaceAll("[^0-9]", "");

        if (digits.isEmpty()) {
            return "*".repeat(value.length());
        }

        int digitsToHide = Math.max(
                0,
                digits.length() - visibleDigits
        );

        StringBuilder result = new StringBuilder();
        int hidden = 0;

        for (char character : value.toCharArray()) {

            if (!Character.isDigit(character)) {
                result.append(character);
                continue;
            }

            if (hidden < digitsToHide) {
                result.append('*');
                hidden++;
            } else {
                result.append(character);
            }
        }

        return result.toString();
    }
}
