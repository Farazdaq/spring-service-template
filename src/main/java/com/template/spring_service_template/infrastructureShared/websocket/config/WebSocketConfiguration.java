package com.template.spring_service_template.infrastructureShared.websocket.config;

import com.template.spring_service_template.infrastructureShared.websocket.security.WebSocketAuthorizationInterceptor;
import com.template.spring_service_template.infrastructureShared.websocket.security.WebSocketJwtChannelInterceptor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration(proxyBeanMethods = false)
@EnableWebSocketMessageBroker
@EnableConfigurationProperties(WebSocketProperties.class)
@ConditionalOnProperty(prefix = "platform.websocket", name = "enabled", havingValue = "true", matchIfMissing = true)
public class WebSocketConfiguration implements WebSocketMessageBrokerConfigurer {

    private final WebSocketProperties properties;
    private final WebSocketJwtChannelInterceptor jwtInterceptor;
    private final WebSocketAuthorizationInterceptor authorizationInterceptor;
    private final TaskScheduler websocketHeartbeatScheduler;

    public WebSocketConfiguration(
            WebSocketProperties properties,
            WebSocketJwtChannelInterceptor jwtInterceptor,
            WebSocketAuthorizationInterceptor authorizationInterceptor,
            @Qualifier("websocketHeartbeatScheduler") TaskScheduler websocketHeartbeatScheduler
    ) {
        this.properties = properties;
        this.jwtInterceptor = jwtInterceptor;
        this.authorizationInterceptor = authorizationInterceptor;
        this.websocketHeartbeatScheduler = websocketHeartbeatScheduler;
    }

    @Bean
    public static TaskScheduler websocketHeartbeatScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(2);
        scheduler.setThreadNamePrefix("websocket-heartbeat-");
        scheduler.setRemoveOnCancelPolicy(true);
        return scheduler;
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.setApplicationDestinationPrefixes(properties.getApplicationDestinationPrefix());
        registry.setUserDestinationPrefix(properties.getUserDestinationPrefix());

        var broker = registry.enableSimpleBroker(
                properties.getBrokerDestinationPrefixes().toArray(String[]::new)
        );
        broker.setHeartbeatValue(new long[]{
                properties.getHeartbeatIncoming().toMillis(),
                properties.getHeartbeatOutgoing().toMillis()
        });
        broker.setTaskScheduler(websocketHeartbeatScheduler);

        registry.setPreservePublishOrder(true);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(jwtInterceptor, authorizationInterceptor);
    }

    @Override
    public void configureWebSocketTransport(
            org.springframework.web.socket.config.annotation.WebSocketTransportRegistration registration
    ) {
        registration.setMessageSizeLimit(properties.getMessageSizeLimit());
        registration.setSendBufferSizeLimit(properties.getSendBufferSizeLimit());
        registration.setSendTimeLimit(properties.getSendTimeLimitMillis());
    }
}
