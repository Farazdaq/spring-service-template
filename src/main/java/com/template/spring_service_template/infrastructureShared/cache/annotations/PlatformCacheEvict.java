
package com.template.spring_service_template.infrastructureShared.cache.annotations;

import com.template.spring_service_template.infrastructureShared.cache.key.CacheKeyStrategy;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.core.annotation.AliasFor;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@CacheEvict(
        cacheNames = {},
        keyGenerator = "keyGenerator"
)
public @interface PlatformCacheEvict {

    /**
     * Cache region names.
     */
    @AliasFor(
            annotation = CacheEvict.class,
            attribute = "cacheNames"
    )
    String[] cacheNames() default {};

    /**
     * Determines which cache identity should be evicted.
     *
     * GLOBAL: Shared cache.
     * USER: Current authenticated user's cache.
     * TENANT: Current tenant's cache.
     */
    CacheKeyStrategy keyStrategy() default CacheKeyStrategy.GLOBAL;

    /**
     * Evicts every entry in the specified cache region.
     */
    @AliasFor(
            annotation = CacheEvict.class,
            attribute = "allEntries"
    )
    boolean allEntries() default false;

    /**
     * Whether eviction happens before method execution.
     */
    @AliasFor(
            annotation = CacheEvict.class,
            attribute = "beforeInvocation"
    )
    boolean beforeInvocation() default false;

    /**
     * Determines when eviction should be applied.
     */
    @AliasFor(
            annotation = CacheEvict.class,
            attribute = "condition"
    )
    String condition() default "";
}
