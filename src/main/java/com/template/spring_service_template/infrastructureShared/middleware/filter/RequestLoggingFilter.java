package com.template.spring_service_template.infrastructureShared.middleware.filter;

import com.template.spring_service_template.infrastructureShared.middleware.context.PlatformRequestContextHolder;
import com.template.spring_service_template.infrastructureShared.middleware.properties.MiddlewareProperties;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log =
            LoggerFactory.getLogger(RequestLoggingFilter.class);

    private final MiddlewareProperties properties;

    public RequestLoggingFilter(MiddlewareProperties properties) {
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        long startTime = System.nanoTime();

        String requestUri = request.getRequestURI();
        String failure = "none";

        if (properties.getLogging().isIncludeQueryString()
                && request.getQueryString() != null) {

            requestUri += "?" + request.getQueryString();
        }

        try {
            filterChain.doFilter(request, response);

        } catch (IOException | ServletException | RuntimeException exception) {

            failure = exception.getClass().getSimpleName();

            throw exception;

        } finally {

            long durationMs =
                    (System.nanoTime() - startTime) / 1_000_000;

            log.info(
                    "HTTP request | method={} | uri={} | status={} | durationMs={} | requestId={} | failure={}",
                    request.getMethod(),
                    requestUri,
                    response.getStatus(),
                    durationMs,
                    PlatformRequestContextHolder.getRequestId(),
                    failure
            );
        }
    }
}