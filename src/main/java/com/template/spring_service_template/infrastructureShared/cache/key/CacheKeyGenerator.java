package com.template.spring_service_template.infrastructureShared.cache.key;

import org.springframework.cache.interceptor.KeyGenerator;

import java.lang.reflect.Method;

public class CacheKeyGenerator implements KeyGenerator {

    @Override
    public Object generate(
            Object target,
            Method method,
            Object... params
    ) {

        return CacheKey.of(params);
    }
}