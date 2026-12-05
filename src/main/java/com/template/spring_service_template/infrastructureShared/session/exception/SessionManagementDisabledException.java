package com.template.spring_service_template.infrastructureShared.session.exception;

public class SessionManagementDisabledException extends RuntimeException {

    public SessionManagementDisabledException() {
        super("Session management is disabled.");
    }
}