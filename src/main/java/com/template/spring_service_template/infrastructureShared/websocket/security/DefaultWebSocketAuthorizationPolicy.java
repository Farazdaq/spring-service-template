package com.template.spring_service_template.infrastructureShared.websocket.security;

import com.template.spring_service_template.infrastructureShared.websocket.contract.WebSocketAuthorizationPolicy;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class DefaultWebSocketAuthorizationPolicy implements WebSocketAuthorizationPolicy {

    @Override
    public boolean isAllowed(
            Authentication authentication,
            StompCommand command,
            String destination
    ) {
        if (authentication == null || !authentication.isAuthenticated()
                || destination == null || destination.isBlank()) {
            return false;
        }

        // Clients may publish only to application handlers, never directly to broker topics.
        if (StompCommand.SEND.equals(command)) {
            return destination.startsWith("/app/");
        }

        // Clients may subscribe only to broker destinations and user destinations.
        if (StompCommand.SUBSCRIBE.equals(command)) {
            return destination.startsWith("/topic/")
                    || destination.startsWith("/queue/")
                    || destination.startsWith("/user/queue/")
                    || destination.startsWith("/user/topic/");
        }

        return true;
    }
}
