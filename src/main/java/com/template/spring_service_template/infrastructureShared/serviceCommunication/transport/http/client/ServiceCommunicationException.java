
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.http.client;

public class ServiceCommunicationException extends RuntimeException {

    private final String service;
    private final String operation;
    private final Integer httpStatus;

    public ServiceCommunicationException(
            String message,
            String service,
            String operation,
            Integer httpStatus,
            Throwable cause
    ) {
        super(message, cause);
        this.service = service;
        this.operation = operation;
        this.httpStatus = httpStatus;
    }

    public String getService() {
        return service;
    }

    public String getOperation() {
        return operation;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }
}
