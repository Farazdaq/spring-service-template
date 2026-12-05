
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.http.server.contract;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import java.util.Objects;

public class ServiceRequestException extends RuntimeException {

    private final HttpStatusCode status;
    private final String errorCode;

    public ServiceRequestException(
            HttpStatusCode status,
            String errorCode,
            String message
    ) {
        super(message);

        this.status = Objects.requireNonNull(
                status,
                "HTTP status must not be null."
        );

        if (errorCode == null || errorCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Error code must not be blank."
            );
        }

        this.errorCode = errorCode;
    }

    public HttpStatusCode getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public static ServiceRequestException badRequest(
            String errorCode,
            String message
    ) {
        return new ServiceRequestException(
                HttpStatus.BAD_REQUEST,
                errorCode,
                message
        );
    }

    public static ServiceRequestException notFound(
            String errorCode,
            String message
    ) {
        return new ServiceRequestException(
                HttpStatus.NOT_FOUND,
                errorCode,
                message
        );
    }

    public static ServiceRequestException conflict(
            String errorCode,
            String message
    ) {
        return new ServiceRequestException(
                HttpStatus.CONFLICT,
                errorCode,
                message
        );
    }

    public static ServiceRequestException forbidden(
            String errorCode,
            String message
    ) {
        return new ServiceRequestException(
                HttpStatus.FORBIDDEN,
                errorCode,
                message
        );
    }
}
