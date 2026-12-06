package com.template.spring_service_template.infrastructureShared.websocket.contract;

import org.springframework.security.core.Authentication;
import org.springframework.messaging.simp.stomp.StompCommand;

public interface WebSocketAuthorizationPolicy {

    boolean isAllowed(Authentication authentication, StompCommand command, String destination);
}
