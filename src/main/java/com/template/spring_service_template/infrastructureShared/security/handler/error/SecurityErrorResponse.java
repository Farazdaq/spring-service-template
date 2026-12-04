
package com.template.spring_service_template.infrastructureShared.security.handler.error;

import java.time.Instant;

public record SecurityErrorResponse(

        Instant timestamp,

        int status,

        String error,

        String code,

        String message,

        String path,

        String requestId,

        String correlationId

) {

    public static SecurityErrorResponse of(
            int status,
            String error,
            SecurityErrorCode code,
            String message,
            String path,
            String requestId,
            String correlationId
    ) {

        return new SecurityErrorResponse(
                Instant.now(),
                status,
                error,
                code.name(),
                message,
                path,
                requestId,
                correlationId
        );
    }
}
