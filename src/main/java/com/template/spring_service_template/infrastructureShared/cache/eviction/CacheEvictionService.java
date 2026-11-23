package com.template.spring_service_template.infrastructureShared.cache.eviction;

import com.template.spring_service_template.infrastructureShared.cache.key.CacheKey;
import com.template.spring_service_template.infrastructureShared.cache.metrics.CacheMetrics;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;


@ConditionalOnProperty(
        prefix = "platform.cache",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
@Service
public class CacheEvictionService {

    private final ApplicationEventPublisher eventPublisher;

    private final CacheManager cacheManager;

    private final CacheMetrics metrics;

    public CacheEvictionService(
            ApplicationEventPublisher eventPublisher,
            CacheManager cacheManager,
            CacheMetrics metrics
    ) {
        this.eventPublisher = eventPublisher;
        this.cacheManager = cacheManager;
        this.metrics = metrics;
    }

    public void evict(String cacheName, Object key) {

        if (cacheName == null || cacheName.isBlank()) {
            throw new IllegalArgumentException(
                    "Cache name cannot be blank"
            );
        }

        String generatedKey = CacheKey.of(key);

        eventPublisher.publishEvent(
                new CacheEvictionEvent(
                        cacheName,
                        generatedKey,
                        false
                )
        );
    }

    public void evictAll(String cacheName) {

        if (cacheName == null || cacheName.isBlank()) {
            throw new IllegalArgumentException(
                    "Cache name cannot be blank"
            );
        }

        eventPublisher.publishEvent(
                new CacheEvictionEvent(
                        cacheName,
                        null,
                        true
                )
        );
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT,
            fallbackExecution = true
    )
    public void handleEviction(CacheEvictionEvent event) {

        org.springframework.cache.Cache cache =
                cacheManager.getCache(event.cacheName());

        if (cache == null) {
            throw new IllegalArgumentException(
                    "Unknown cache: " + event.cacheName()
            );
        }

        if (event.allEntries()) {
            cache.clear();
        } else {
            cache.evict(event.key());
        }

        metrics.recordEviction(event.cacheName());
    }
}