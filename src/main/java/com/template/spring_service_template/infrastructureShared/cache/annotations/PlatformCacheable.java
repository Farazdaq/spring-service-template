package com.template.spring_service_template.infrastructureShared.cache.annotations;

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

    @AliasFor(
            annotation = Cacheable.class,
            attribute = "cacheNames"
    )
    String[] cacheNames() default {};

    @AliasFor(
            annotation = Cacheable.class,
            attribute = "condition"
    )
    String condition() default "";

    @AliasFor(
            annotation = Cacheable.class,
            attribute = "unless"
    )
    String unless() default "";

    @AliasFor(
            annotation = Cacheable.class,
            attribute = "sync"
    )
    boolean sync() default false;
}