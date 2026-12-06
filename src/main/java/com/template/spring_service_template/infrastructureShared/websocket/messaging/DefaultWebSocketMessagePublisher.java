package com.template.spring_service_template.infrastructureShared.websocket.messaging;

import com.template.spring_service_template.infrastructureShared.websocket.contract.WebSocketMessagePublisher;
import com.template.spring_service_template.infrastructureShared.websocket.model.WebSocketMessage;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class DefaultWebSocketMessagePublisher implements WebSocketMessagePublisher {

    private static final Pattern SAFE_DESTINATION = Pattern.compile("[A-Za-z0-9._-]+");
    private final SimpMessagingTemplate messagingTemplate;

    public DefaultWebSocketMessagePublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    public void sendToUser(String subject, String destination, WebSocketMessage<?> message) {
        requireSafe(subject, "subject");
        requireSafe(destination, "destination");
        messagingTemplate.convertAndSendToUser(subject, "/queue/" + destination, message);
    }

    @Override
    public void sendToTopic(String destination, WebSocketMessage<?> message) {
        requireSafe(destination, "destination");
        messagingTemplate.convertAndSend("/topic/" + destination, message);
    }

    @Override
    public void sendToRoom(String roomId, WebSocketMessage<?> message) {
        requireSafe(roomId, "roomId");
        messagingTemplate.convertAndSend("/topic/rooms/" + roomId, message);
    }

    private void requireSafe(String value, String name) {
        if (value == null || !SAFE_DESTINATION.matcher(value).matches()) {
            throw new IllegalArgumentException(name + " contains invalid destination characters.");
        }
    }
}
