package com.template.spring_service_template.infrastructureShared.websocket.connection;

import com.template.spring_service_template.infrastructureShared.websocket.contract.WebSocketSessionRegistry;
import com.template.spring_service_template.infrastructureShared.websocket.model.WebSocketSessionInfo;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class DefaultWebSocketSessionRegistry implements WebSocketSessionRegistry {

    private final ConcurrentMap<String, WebSocketSessionInfo> sessions = new ConcurrentHashMap<>();

    @Override
    public void register(WebSocketSessionInfo session) {
        sessions.put(session.sessionId(), session);
    }

    @Override
    public void remove(String sessionId) {
        if (sessionId != null) {
            sessions.remove(sessionId);
        }
    }

    @Override
    public List<WebSocketSessionInfo> findBySubject(String subject) {
        return sessions.values().stream()
                .filter(session -> session.subject().equals(subject))
                .toList();
    }

    @Override
    public List<WebSocketSessionInfo> findAll() {
        return List.copyOf(sessions.values());
    }

    @Override
    public int activeSessionCount() {
        return sessions.size();
    }
}
