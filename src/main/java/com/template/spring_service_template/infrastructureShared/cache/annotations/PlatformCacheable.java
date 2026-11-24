
package com.template.spring_service_template.infrastructureShared.cache.annotations;

import com.template.spring_service_template.infrastructureShared.cache.key.CacheKeyStrategy;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.annotation.AliasFor;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Cacheable(
        cacheNames = {},
        keyGenerator = "keyGenerator"
)
public @interface PlatformCacheable {

    /**
     * Cache region names.
     */
    @AliasFor(
            annotation = Cacheable.class,
            attribute = "cacheNames"
    )
    String[] cacheNames() default {};

    /**
     * Determines how cache entries are isolated.
     *
     * GLOBAL: Shared across users.
     * USER: Separate cache entry per authenticated user.
     * TENANT: Separate cache entry per tenant.
     */
    CacheKeyStrategy keyStrategy() default CacheKeyStrategy.GLOBAL;

    /**
     * Determines when caching should be applied.
     */
    @AliasFor(
            annotation = Cacheable.class,
            attribute = "condition"
    )
    String condition() default "";

    /**
     * Determines when the result should not be cached.
     */
    @AliasFor(
            annotation = Cacheable.class,
            attribute = "unless"
    )
    String unless() default "";

    /**
     * Synchronizes cache loading for the same key.
     */
    @AliasFor(
            annotation = Cacheable.class,
            attribute = "sync"
    )
    boolean sync() default false;
}
