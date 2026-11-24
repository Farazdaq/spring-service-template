package com.template.spring_service_template;

import com.template.spring_service_template.infrastructureShared.cache.annotations.PlatformCacheable;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Aspect
@Component
public class PlatformCacheAspect {

    private static final Logger log =
            LoggerFactory.getLogger(PlatformCacheAspect.class);

    private final CacheManager cacheManager;

    public PlatformCacheAspect(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @Around("@annotation(platformCacheable)")
    public Object handleCache(
            ProceedingJoinPoint joinPoint,
            PlatformCacheable platformCacheable
    ) throws Throwable {

        String cacheName = platformCacheable.cacheNames()[0];

        Cache cache = cacheManager.getCache(cacheName);

        if (cache == null) {
            log.warn("[CACHE DISABLED] Cache '{}' was not found. Executing method.",
                    cacheName);

            return joinPoint.proceed();
        }

        MethodSignature signature =
                (MethodSignature) joinPoint.getSignature();

        Method method = signature.getMethod();

        Object[] args = joinPoint.getArgs();

        // This example assumes your cache key is based on method arguments.
        // Replace this with your shared CacheKeyGenerator if applicable.
        String key = method.getName();

        if (args.length > 0) {
            key += ":" + String.join(":",
                    java.util.Arrays.stream(args)
                            .map(String::valueOf)
                            .toList());
        }

        Cache.ValueWrapper cachedValue = cache.get(key);

        if (cachedValue != null) {

            log.info("[CACHE HIT] Cache: '{}', Key: '{}', Method: '{}'",
                    cacheName, key, method.getName());

            return cachedValue.get();
        }

        log.info("[CACHE MISS] Cache: '{}', Key: '{}', Method: '{}'",
                cacheName, key, method.getName());

        Object result = joinPoint.proceed();

        if (result != null) {
            cache.put(key, result);

            log.info("[CACHE STORE] Cache: '{}', Key: '{}'",
                    cacheName, key);
        }

        return result;
    }
}
