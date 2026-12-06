package com.template.spring_service_template.infrastructureShared.websocket.model;

import java.time.Instant;

public record WebSocketSessionInfo(
        String sessionId,
        String subject,
        String tenantId,
        boolean user,
        boolean client,
        Instant connectedAt
) {}
