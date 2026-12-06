package com.template.spring_service_template.infrastructureShared.websocket.security;

import com.template.spring_service_template.infrastructureShared.security.authentication.jwt.JwtAuthenticationConverter;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;

@Component
public class WebSocketJwtChannelInterceptor implements ChannelInterceptor {

    private final JwtDecoder jwtDecoder;
    private final JwtAuthenticationConverter jwtAuthenticationConverter;

    public WebSocketJwtChannelInterceptor(
            JwtDecoder jwtDecoder,
            JwtAuthenticationConverter jwtAuthenticationConverter
    ) {
        this.jwtDecoder = jwtDecoder;
        this.jwtAuthenticationConverter = jwtAuthenticationConverter;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authorization = accessor.getFirstNativeHeader("Authorization");

            if (authorization == null || !authorization.startsWith("Bearer ")) {
                throw new WebSocketAuthenticationException(
                        "A Bearer token is required in the STOMP CONNECT frame."
                );
            }

            String token = authorization.substring(7).trim();
            if (token.isEmpty()) {
                throw new WebSocketAuthenticationException("Bearer token is empty.");
            }

            try {
                Jwt jwt = jwtDecoder.decode(token);
                var authentication = jwtAuthenticationConverter.convert(jwt);
                if (authentication == null || !authentication.isAuthenticated()) {
                    throw new WebSocketAuthenticationException("JWT authentication failed.");
                }
                accessor.setUser(authentication);
            } catch (WebSocketAuthenticationException exception) {
                throw exception;
            } catch (RuntimeException exception) {
                throw new WebSocketAuthenticationException(
                        "WebSocket JWT authentication failed.", exception
                );
            }
        }

        return org.springframework.messaging.support.MessageBuilder.createMessage(
                message.getPayload(), accessor.getMessageHeaders()
        );
    }
}
