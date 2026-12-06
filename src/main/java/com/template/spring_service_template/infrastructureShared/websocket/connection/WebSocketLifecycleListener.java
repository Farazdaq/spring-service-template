
package com.template.spring_service_template.infrastructureShared.websocket.connection;

import com.template.spring_service_template.infrastructureShared.security.authentication.principal.PlatformPrincipal;
import com.template.spring_service_template.infrastructureShared.websocket.contract.WebSocketSessionRegistry;
import com.template.spring_service_template.infrastructureShared.websocket.model.WebSocketSessionInfo;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.time.Instant;

@Component
public class WebSocketLifecycleListener {

    private final WebSocketSessionRegistry sessionRegistry;

    public WebSocketLifecycleListener(
            WebSocketSessionRegistry sessionRegistry
    ) {
        this.sessionRegistry = sessionRegistry;
    }

    @EventListener
    public void onConnected(SessionConnectedEvent event) {

        StompHeaderAccessor accessor =
                StompHeaderAccessor.wrap(event.getMessage());

        if (accessor.getSessionId() == null
                || !(accessor.getUser() instanceof Authentication authentication)
                || !(authentication.getPrincipal() instanceof PlatformPrincipal principal)) {
            return;
        }

        sessionRegistry.register(new WebSocketSessionInfo(
                accessor.getSessionId(),
                principal.getSubject(),
                principal.getTenantId(),
                principal.isUser(),
                principal.isClient(),
                Instant.now()
        ));
    }

    @EventListener
    public void onDisconnected(SessionDisconnectEvent event) {
        sessionRegistry.remove(event.getSessionId());
    }
}
