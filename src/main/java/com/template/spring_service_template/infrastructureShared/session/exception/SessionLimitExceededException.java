package com.template.spring_service_template.infrastructureShared.session.exception;

public class SessionLimitExceededException extends RuntimeException {

    public SessionLimitExceededException(String message) {
        super(message);
    }
}