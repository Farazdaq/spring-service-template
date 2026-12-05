
package com.template.spring_service_template.infrastructureShared.serviceCommunication.config;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageTransportType;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "platform.communication")
public class ServiceCommunicationProperties {

    private boolean enabled = true;

    private MessageTransportType eventTransport =
            MessageTransportType.LOCAL;

    private MessageTransportType requestTransport =
            MessageTransportType.REST;

    private String serviceName = "spring-service-template";

    private final Map<String, String> services = new LinkedHashMap<>();

    private final Retry retry = new Retry();

    private final Outbox outbox = new Outbox();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public MessageTransportType getEventTransport() {
        return eventTransport;
    }

    public void setEventTransport(MessageTransportType eventTransport) {
        this.eventTransport = eventTransport;
    }

    public MessageTransportType getRequestTransport() {
        return requestTransport;
    }

    public void setRequestTransport(MessageTransportType requestTransport) {
        this.requestTransport = requestTransport;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public Map<String, String> getServices() {
        return services;
    }

    public Retry getRetry() {
        return retry;
    }

    public Outbox getOutbox() {
        return outbox;
    }

    public static class Retry {

        private boolean enabled = true;
        private int maxAttempts = 3;
        private Duration initialDelay = Duration.ofSeconds(1);
        private double multiplier = 2.0;
        private Duration maxDelay = Duration.ofSeconds(30);

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getMaxAttempts() {
            return maxAttempts;
        }

        public void setMaxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
        }

        public Duration getInitialDelay() {
            return initialDelay;
        }

        public void setInitialDelay(Duration initialDelay) {
            this.initialDelay = initialDelay;
        }

        public double getMultiplier() {
            return multiplier;
        }

        public void setMultiplier(double multiplier) {
            this.multiplier = multiplier;
        }

        public Duration getMaxDelay() {
            return maxDelay;
        }

        public void setMaxDelay(Duration maxDelay) {
            this.maxDelay = maxDelay;
        }
    }

    public static class Outbox {

        private boolean enabled = false;
        private int batchSize = 100;
        private Duration pollingInterval = Duration.ofSeconds(5);

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getBatchSize() {
            return batchSize;
        }

        public void setBatchSize(int batchSize) {
            this.batchSize = batchSize;
        }

        public Duration getPollingInterval() {
            return pollingInterval;
        }

        public void setPollingInterval(Duration pollingInterval) {
            this.pollingInterval = pollingInterval;
        }
    }
}
