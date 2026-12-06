package com.template.spring_service_template.infrastructureShared.websocket.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "platform.websocket", name = "enabled", havingValue = "true", matchIfMissing = true)
public class WebSocketEndpointConfiguration implements WebSocketMessageBrokerConfigurer {

    private final WebSocketProperties properties;

    public WebSocketEndpointConfiguration(WebSocketProperties properties) {
        this.properties = properties;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint(properties.getEndpoint())
                .setAllowedOriginPatterns(
                        properties.getAllowedOriginPatterns().toArray(String[]::new)
                );
    }
}
