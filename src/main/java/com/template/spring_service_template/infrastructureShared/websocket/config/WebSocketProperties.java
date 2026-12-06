package com.template.spring_service_template.infrastructureShared.websocket.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "platform.websocket")
public class WebSocketProperties {

    private boolean enabled = true;
    private String endpoint = "/ws";
    private List<String> allowedOriginPatterns = new ArrayList<>(List.of("http://localhost:*"));
    private String applicationDestinationPrefix = "/app";
    private String userDestinationPrefix = "/user";
    private List<String> brokerDestinationPrefixes = new ArrayList<>(List.of("/topic", "/queue"));
    private Duration heartbeatIncoming = Duration.ofSeconds(30);
    private Duration heartbeatOutgoing = Duration.ofSeconds(30);
    private int messageSizeLimit = 64 * 1024;
    private int sendBufferSizeLimit = 512 * 1024;
    private int sendTimeLimitMillis = 15_000;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
    public List<String> getAllowedOriginPatterns() { return allowedOriginPatterns; }
    public void setAllowedOriginPatterns(List<String> value) { this.allowedOriginPatterns = value; }
    public String getApplicationDestinationPrefix() { return applicationDestinationPrefix; }
    public void setApplicationDestinationPrefix(String value) { this.applicationDestinationPrefix = value; }
    public String getUserDestinationPrefix() { return userDestinationPrefix; }
    public void setUserDestinationPrefix(String value) { this.userDestinationPrefix = value; }
    public List<String> getBrokerDestinationPrefixes() { return brokerDestinationPrefixes; }
    public void setBrokerDestinationPrefixes(List<String> value) { this.brokerDestinationPrefixes = value; }
    public Duration getHeartbeatIncoming() { return heartbeatIncoming; }
    public void setHeartbeatIncoming(Duration value) { this.heartbeatIncoming = value; }
    public Duration getHeartbeatOutgoing() { return heartbeatOutgoing; }
    public void setHeartbeatOutgoing(Duration value) { this.heartbeatOutgoing = value; }
    public int getMessageSizeLimit() { return messageSizeLimit; }
    public void setMessageSizeLimit(int value) { this.messageSizeLimit = value; }
    public int getSendBufferSizeLimit() { return sendBufferSizeLimit; }
    public void setSendBufferSizeLimit(int value) { this.sendBufferSizeLimit = value; }
    public int getSendTimeLimitMillis() { return sendTimeLimitMillis; }
    public void setSendTimeLimitMillis(int value) { this.sendTimeLimitMillis = value; }
}
