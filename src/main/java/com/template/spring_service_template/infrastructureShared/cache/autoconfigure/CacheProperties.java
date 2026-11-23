package com.template.spring_service_template.infrastructureShared.cache.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "platform.cache")
public class CacheProperties {

    private boolean enabled = true;

    private String serviceName = "platform";

    private java.time.Duration defaultTtl =
            java.time.Duration.ofMinutes(10);

    private boolean cacheNullValues = false;

    private boolean metricsEnabled = true;

    private Map<String, java.time.Duration> ttl =
            new HashMap<>();

    private Serialization serialization = new Serialization();


    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }


    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }


    public java.time.Duration getDefaultTtl() {
        return defaultTtl;
    }

    public void setDefaultTtl(java.time.Duration defaultTtl) {
        this.defaultTtl = defaultTtl;
    }


    public boolean isCacheNullValues() {
        return cacheNullValues;
    }

    public void setCacheNullValues(boolean cacheNullValues) {
        this.cacheNullValues = cacheNullValues;
    }


    public boolean isMetricsEnabled() {
        return metricsEnabled;
    }

    public void setMetricsEnabled(boolean metricsEnabled) {
        this.metricsEnabled = metricsEnabled;
    }


    public Map<String, java.time.Duration> getTtl() {
        return ttl;
    }

    public void setTtl(Map<String, java.time.Duration> ttl) {
        this.ttl = ttl;
    }


    public Serialization getSerialization() {
        return serialization;
    }

    public void setSerialization(Serialization serialization) {
        this.serialization = serialization;
    }


    public static class Serialization {

        private List<String> allowedPackages =
                new ArrayList<>(List.of("com.template."));

        public List<String> getAllowedPackages() {
            return allowedPackages;
        }

        public void setAllowedPackages(List<String> allowedPackages) {
            this.allowedPackages = allowedPackages;
        }
    }


}
