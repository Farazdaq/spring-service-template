package com.template.spring_service_template.infrastructureShared.cache.config;


import com.template.spring_service_template.infrastructureShared.cache.autoconfigure.CacheProperties;
import com.template.spring_service_template.infrastructureShared.cache.key.CacheKeyGenerator;
import com.template.spring_service_template.infrastructureShared.cache.serializer.CacheSerializer;
import com.template.spring_service_template.infrastructureShared.cache.serializer.JsonCacheSerializer;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class CacheSettings {

    @Bean
    public CacheSerializer cacheSerializer(
            CacheProperties properties
    ) {
        return new JsonCacheSerializer(properties);
    }

    @Bean(name = "keyGenerator")
    public CacheKeyGenerator cacheKeyGenerator() {
        return new CacheKeyGenerator();
    }

    @Bean
    public CacheManager cacheManager(
            RedisConnectionFactory connectionFactory,
            CacheSerializer serializer,
            CacheProperties properties
    ) {

        validateProperties(properties);

        RedisCacheConfiguration configuration =
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(properties.getDefaultTtl())
                        .serializeKeysWith(
                                RedisSerializationContext.SerializationPair
                                        .fromSerializer(new StringRedisSerializer())
                        )
                        .serializeValuesWith(
                                RedisSerializationContext.SerializationPair
                                        .fromSerializer(serializer)
                        )
                        .computePrefixWith(cacheName ->
                                properties.getServiceName()
                                        + ":" + cacheName + "::"
                        );

        if (!properties.isCacheNullValues()) {
            configuration = configuration.disableCachingNullValues();
        }

        final RedisCacheConfiguration defaults = configuration;

        Map<String, RedisCacheConfiguration> configurations =
                new HashMap<>();

        properties.getTtl().forEach((cacheName, ttl) ->
                configurations.put(
                        cacheName,
                        defaults.entryTtl(ttl)
                )
        );

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaults)
                .withInitialCacheConfigurations(configurations)
                .transactionAware()
                .enableStatistics()
                .build();
    }

    private void validateProperties(CacheProperties properties) {

        if (properties.getServiceName() == null
                || properties.getServiceName().isBlank()) {
            throw new IllegalArgumentException(
                    "Cache service name cannot be blank"
            );
        }

        if (properties.getDefaultTtl() == null
                || properties.getDefaultTtl().isNegative()
                || properties.getDefaultTtl().isZero()) {
            throw new IllegalArgumentException(
                    "Default cache TTL must be positive"
            );
        }

        properties.getTtl().forEach((name, ttl) -> {

            if (name == null || name.isBlank()
                    || ttl == null
                    || ttl.isNegative()
                    || ttl.isZero()) {

                throw new IllegalArgumentException(
                        "Invalid cache TTL configuration: " + name
                );
            }
        });
    }
}