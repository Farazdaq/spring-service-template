package com.template.spring_service_template.infrastructureShared.cache.annotations;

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

    @AliasFor(
            annotation = CacheEvict.class,
            attribute = "cacheNames"
    )
    String[] cacheNames() default {};

    @AliasFor(
            annotation = CacheEvict.class,
            attribute = "allEntries"
    )
    boolean allEntries() default false;

    @AliasFor(
            annotation = CacheEvict.class,
            attribute = "beforeInvocation"
    )
    boolean beforeInvocation() default false;

    @AliasFor(
            annotation = CacheEvict.class,
            attribute = "condition"
    )
    String condition() default "";
}
