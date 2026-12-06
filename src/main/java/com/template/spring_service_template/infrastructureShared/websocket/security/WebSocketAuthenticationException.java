package com.template.spring_service_template.infrastructureShared.websocket.security;

public class WebSocketAuthenticationException extends RuntimeException {

    public WebSocketAuthenticationException(String message) {
        super(message);
    }

    public WebSocketAuthenticationException(String message, Throwable cause) {
        super(message, cause);
    }
}
