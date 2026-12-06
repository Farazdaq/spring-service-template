package com.template.spring_service_template.infrastructureShared.websocket.security;

import com.template.spring_service_template.infrastructureShared.websocket.contract.WebSocketAuthorizationPolicy;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class WebSocketAuthorizationInterceptor implements ChannelInterceptor {

    private final WebSocketAuthorizationPolicy authorizationPolicy;

    public WebSocketAuthorizationInterceptor(WebSocketAuthorizationPolicy authorizationPolicy) {
        this.authorizationPolicy = authorizationPolicy;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        StompCommand command = accessor.getCommand();

        if (command == StompCommand.SEND || command == StompCommand.SUBSCRIBE) {
            if (!(accessor.getUser() instanceof Authentication authentication)) {
                throw new WebSocketAuthenticationException(
                        "Authenticated WebSocket identity is required."
                );
            }

            if (!authorizationPolicy.isAllowed(
                    authentication, command, accessor.getDestination()
            )) {
                throw new WebSocketAuthenticationException(
                        "Not authorized for WebSocket destination: "
                                + accessor.getDestination()
                );
            }
        }

        return message;
    }
}
