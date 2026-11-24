package com.template.spring_service_template.infrastructureShared.middleware.interceptor;

import com.template.spring_service_template.infrastructureShared.middleware.properties.MiddlewareProperties;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.jspecify.annotations.NonNull;
import org.springframework.web.servlet.HandlerInterceptor;

public class RequestTimingInterceptor implements HandlerInterceptor {

    private static final String START_TIME_ATTRIBUTE =
            RequestTimingInterceptor.class.getName() + ".START_TIME";

    private final MiddlewareProperties properties;

    public RequestTimingInterceptor(MiddlewareProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull Object handler
    ) {

        request.setAttribute(
                START_TIME_ATTRIBUTE,
                System.nanoTime()
        );

        return true;
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull Object handler,
            Exception exception
    ) {

        Object startTimeAttribute =
                request.getAttribute(START_TIME_ATTRIBUTE);

        if (!(startTimeAttribute instanceof Long startTime)) {
            return;
        }

        long durationMs =
                (System.nanoTime() - startTime) / 1_000_000;

        if (properties.getTiming().isIncludeResponseHeader()) {
            response.setHeader(
                    properties.getTiming().getResponseHeaderName(),
                    durationMs + "ms"
            );
        }
    }
}