package com.template.spring_service_template.infrastructureShared.security.cryptography.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "platform.security.cryptography")
public class CryptographyProperties {

    private boolean enabled = false;

    private String activeKeyId = "v1";

    private Map<String, String> keys = new HashMap<>();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getActiveKeyId() {
        return activeKeyId;
    }

    public void setActiveKeyId(String activeKeyId) {
        this.activeKeyId = activeKeyId;
    }

    public Map<String, String> getKeys() {
        return keys;
    }

    public void setKeys(Map<String, String> keys) {
        this.keys = keys == null
                ? new HashMap<>()
                : new HashMap<>(keys);
    }
}