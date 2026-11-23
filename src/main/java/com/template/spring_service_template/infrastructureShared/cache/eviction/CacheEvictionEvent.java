package com.template.spring_service_template.infrastructureShared.cache.eviction;

public record CacheEvictionEvent(
        String cacheName,
        String key,
        boolean allEntries
) {
}