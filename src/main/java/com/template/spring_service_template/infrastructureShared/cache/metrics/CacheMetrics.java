package com.template.spring_service_template.infrastructureShared.cache.metrics;

import com.template.spring_service_template.infrastructureShared.cache.autoconfigure.CacheProperties;
import io.micrometer.core.instrument.MeterRegistry;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;


@ConditionalOnProperty(
        prefix = "platform.cache",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
@Component
public class CacheMetrics {

    private final MeterRegistry registry;

    private final CacheProperties properties;

    public CacheMetrics(
            ObjectProvider<MeterRegistry> registryProvider,
            CacheProperties properties
    ) {
        this.registry = registryProvider.getIfAvailable();
        this.properties = properties;
    }

    public void recordHit(String cacheName) {
        increment("hit", cacheName);
    }

    public void recordMiss(String cacheName) {
        increment("miss", cacheName);
    }

    public void recordWrite(String cacheName) {
        increment("write", cacheName);
    }

    public void recordEviction(String cacheName) {
        increment("eviction", cacheName);
    }

    private void increment(String operation, String cacheName) {

        if (!properties.isMetricsEnabled() || registry == null) {
            return;
        }

        registry.counter(
                "platform.cache.operations",
                "operation", operation,
                "cache", cacheName
        ).increment();
    }
}