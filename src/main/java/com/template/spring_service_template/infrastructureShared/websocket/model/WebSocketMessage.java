package com.template.spring_service_template.infrastructureShared.websocket.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record WebSocketMessage<T>(
        UUID messageId,
        WebSocketMessageType type,
        String event,
        Instant occurredAt,
        T payload
) {
    public WebSocketMessage {
        Objects.requireNonNull(messageId, "messageId must not be null");
        Objects.requireNonNull(type, "type must not be null");
        if (event == null || event.isBlank()) {
            throw new IllegalArgumentException("event must not be blank");
        }
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public static <T> WebSocketMessage<T> create(
            WebSocketMessageType type, String event, T payload
    ) {
        return new WebSocketMessage<>(UUID.randomUUID(), type, event, Instant.now(), payload);
    }
}
