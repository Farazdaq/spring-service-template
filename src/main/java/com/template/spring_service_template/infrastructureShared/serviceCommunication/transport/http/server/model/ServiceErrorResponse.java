
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.http.server.model;

import java.time.Instant;

public record ServiceErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String code,
        String message,
        String path,
        String correlationId
) {

    public static ServiceErrorResponse create(
            int status,
            String error,
            String code,
            String message,
            String path,
            String correlationId
    ) {
        return new ServiceErrorResponse(
                Instant.now(),
                status,
                error,
                code,
                message,
                path,
                correlationId
        );
    }
}
