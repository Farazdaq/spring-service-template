package com.template.spring_service_template.infrastructureShared.security.token;

public record TokenValidationResult(

        boolean valid,

        String errorCode,

        String description

) {

    public static TokenValidationResult success() {

        return new TokenValidationResult(
                true,
                null,
                null
        );
    }

    public static TokenValidationResult failure(
            String errorCode,
            String description
    ) {

        return new TokenValidationResult(
                false,
                errorCode,
                description
        );
    }
}