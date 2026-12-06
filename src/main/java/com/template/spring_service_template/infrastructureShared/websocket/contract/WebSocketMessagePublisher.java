package com.template.spring_service_template.infrastructureShared.websocket.contract;

import com.template.spring_service_template.infrastructureShared.websocket.model.WebSocketMessage;

public interface WebSocketMessagePublisher {

    void sendToUser(String subject, String destination, WebSocketMessage<?> message);

    void sendToTopic(String destination, WebSocketMessage<?> message);

    void sendToRoom(String roomId, WebSocketMessage<?> message);
}
