
package com.template.spring_service_template.infrastructureShared.cache.key;

import com.template.spring_service_template.infrastructureShared.cache.annotations.PlatformCacheable;

import org.springframework.aop.support.AopUtils;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.ClassUtils;

import java.lang.reflect.Method;

public class CacheKeyGenerator implements KeyGenerator {

    @Override
    public Object generate(
            Object target,
            Method method,
            Object... params
    ) {

        // Resolve the actual implementation method behind an AOP proxy.
        Class<?> targetClass = ClassUtils.getUserClass(target);

        Method specificMethod =
                AopUtils.getMostSpecificMethod(method, targetClass);

        // Find @PlatformCacheable on the implementation method.
        PlatformCacheable annotation =
                AnnotatedElementUtils.findMergedAnnotation(
                        specificMethod,
                        PlatformCacheable.class
                );

        // Fall back to the original method.
        if (annotation == null) {
            annotation = AnnotatedElementUtils.findMergedAnnotation(
                    method,
                    PlatformCacheable.class
            );
        }

        // Fall back to the implementation class.
        if (annotation == null) {
            annotation = AnnotatedElementUtils.findMergedAnnotation(
                    targetClass,
                    PlatformCacheable.class
            );
        }

        // Preserve existing GLOBAL behavior.
        if (annotation == null) {
            return CacheKey.of(params);
        }

        return switch (annotation.keyStrategy()) {

            case GLOBAL -> CacheKey.of(params);

            case USER -> {
                String userId = getAuthenticatedUserId();

                Object[] keyParams = new Object[params.length + 1];

                keyParams[0] = "user:" + userId;

                System.arraycopy(
                        params,
                        0,
                        keyParams,
                        1,
                        params.length
                );

                yield CacheKey.of(keyParams);
            }

            case TENANT -> throw new UnsupportedOperationException(
                    "TENANT cache strategy requires a tenant identity provider."
            );
        };
    }

    /**
     * Retrieves the authenticated user's identity.
     */
    private String getAuthenticatedUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            throw new IllegalStateException(
                    "USER cache strategy requires an authenticated user."
            );
        }

        return authentication.getName();
    }
}
