
package com.template.spring_service_template.infrastructureShared.ratelimit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "platform.ratelimit")
public class RateLimitProperties {

    /**
     * Whether forwarded client IP headers may be used.
     *
     * Disabled by default because these headers can be forged
     * when the application is directly accessible by clients.
     */
    private boolean useForwardedHeaders = false;

    /**
     * IP addresses or CIDR ranges of trusted reverse proxies.
     *
     * Examples:
     * 10.0.0.10
     * 10.0.0.0/24
     * 2001:db8::/32
     */
    private List<String> trustedProxies = new ArrayList<>();

    private boolean enabled = true;

    private String keyPrefix = "spring_service_template:ratelimit:";

    private String defaultPolicy = "default";

    /**
     * If true, requests continue when Redis is unavailable.
     * If false, requests requiring rate-limit evaluation are rejected.
     */
    private boolean failOpen = false;

    private Map<String, Policy> policies = createDefaultPolicies();

    private List<Rule> rules = new ArrayList<>();

    private static Map<String, Policy> createDefaultPolicies() {
        Map<String, Policy> defaults = new LinkedHashMap<>();

        defaults.put(
                "default",
                new Policy(true, 100, 100, Duration.ofMinutes(1))
        );

        return defaults;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getKeyPrefix() {
        return keyPrefix;
    }

    public void setKeyPrefix(String keyPrefix) {
        this.keyPrefix = keyPrefix;
    }

    public String getDefaultPolicy() {
        return defaultPolicy;
    }

    public boolean isUseForwardedHeaders() {
        return useForwardedHeaders;
    }

    public void setUseForwardedHeaders(boolean useForwardedHeaders) {
        this.useForwardedHeaders = useForwardedHeaders;
    }

    public List<String> getTrustedProxies() {
        return trustedProxies;
    }

    public void setTrustedProxies(List<String> trustedProxies) {
        this.trustedProxies = trustedProxies;
    }

    public void setDefaultPolicy(String defaultPolicy) {
        this.defaultPolicy = defaultPolicy;
    }

    public boolean isFailOpen() {
        return failOpen;
    }

    public void setFailOpen(boolean failOpen) {
        this.failOpen = failOpen;
    }

    public Map<String, Policy> getPolicies() {
        return policies;
    }

    public void setPolicies(Map<String, Policy> policies) {
        this.policies = policies;
    }

    public List<Rule> getRules() {
        return rules;
    }

    public void setRules(List<Rule> rules) {
        this.rules = rules;
    }

    public static class Policy {

        private boolean enabled = true;

        /**
         * Maximum token capacity.
         */
        private long capacity;

        /**
         * Number of tokens restored per refill period.
         */
        private long refillTokens;

        /**
         * Time required to restore refillTokens.
         */
        private Duration refillPeriod;

        public Policy() {
        }

        public Policy(
                boolean enabled,
                long capacity,
                long refillTokens,
                Duration refillPeriod
        ) {
            this.enabled = enabled;
            this.capacity = capacity;
            this.refillTokens = refillTokens;
            this.refillPeriod = refillPeriod;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public long getCapacity() {
            return capacity;
        }

        public void setCapacity(long capacity) {
            this.capacity = capacity;
        }

        public long getRefillTokens() {
            return refillTokens;
        }

        public void setRefillTokens(long refillTokens) {
            this.refillTokens = refillTokens;
        }

        public Duration getRefillPeriod() {
            return refillPeriod;
        }



        public void setRefillPeriod(Duration refillPeriod) {
            this.refillPeriod = refillPeriod;
        }
    }

    public static class Rule {

        /**
         * Ant-style path pattern, for example /api/products/**
         */
        private String pathPattern;

        /**
         * HTTP methods. An empty list means all methods.
         */
        private List<String> methods = new ArrayList<>();

        /**
         * Name of the policy to apply.
         */
        private String policy;

        /**
         * IP, USER, CLIENT, or TENANT.
         */
        private String keyType = "IP";

        public String getPathPattern() {
            return pathPattern;
        }

        public void setPathPattern(String pathPattern) {
            this.pathPattern = pathPattern;
        }

        public List<String> getMethods() {
            return methods;
        }

        public void setMethods(List<String> methods) {
            this.methods = methods;
        }

        public String getPolicy() {
            return policy;
        }

        public void setPolicy(String policy) {
            this.policy = policy;
        }

        public String getKeyType() {
            return keyType;
        }

        public void setKeyType(String keyType) {
            this.keyType = keyType;
        }
    }
}
