
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.http.server.exception;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.http.server.contract.ServiceRequestException;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.http.server.model.ServiceErrorResponse;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ServiceCommunicationExceptionHandler {

    private static final String CORRELATION_ID_HEADER =
            "X-Correlation-ID";

    @ExceptionHandler(ServiceRequestException.class)
    public ResponseEntity<ServiceErrorResponse> handleServiceRequestException(
            ServiceRequestException exception,
            HttpServletRequest request
    ) {

        int statusCode = exception.getStatus().value();

        String error = HttpStatus.resolve(statusCode) != null
                ? HttpStatus.resolve(statusCode).getReasonPhrase()
                : "HTTP Error";

        ServiceErrorResponse response = ServiceErrorResponse.create(
                statusCode,
                error,
                exception.getErrorCode(),
                exception.getMessage(),
                request.getRequestURI(),
                request.getHeader(CORRELATION_ID_HEADER)
        );

        return ResponseEntity
                .status(exception.getStatus())
                .body(response);
    }
}
