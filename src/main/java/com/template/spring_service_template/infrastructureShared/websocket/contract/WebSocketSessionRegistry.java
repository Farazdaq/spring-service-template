package com.template.spring_service_template.infrastructureShared.websocket.contract;

import com.template.spring_service_template.infrastructureShared.websocket.model.WebSocketSessionInfo;

import java.util.List;

public interface WebSocketSessionRegistry {

    void register(WebSocketSessionInfo session);

    void remove(String sessionId);

    List<WebSocketSessionInfo> findBySubject(String subject);

    List<WebSocketSessionInfo> findAll();

    int activeSessionCount();
}
