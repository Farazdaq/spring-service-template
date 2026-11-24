package com.template.spring_service_template.infrastructureShared.middleware.filter;

import com.template.spring_service_template.infrastructureShared.middleware.context.PlatformRequestContextHolder;
import com.template.spring_service_template.infrastructureShared.middleware.context.RequestContext;
import com.template.spring_service_template.infrastructureShared.middleware.propagation.CorrelationIdResolver;
import com.template.spring_service_template.infrastructureShared.middleware.properties.MiddlewareProperties;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;

public class RequestContextFilter extends OncePerRequestFilter {

    private final MiddlewareProperties properties;
    private final CorrelationIdResolver correlationIdResolver;

    public RequestContextFilter(
            MiddlewareProperties properties,
            CorrelationIdResolver correlationIdResolver
    ) {
        this.properties = properties;
        this.correlationIdResolver = correlationIdResolver;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String requestId = UUID.randomUUID().toString();

        String correlationId = correlationIdResolver.resolve(
                request.getHeader("X-Correlation-ID")
        );

        RequestContext context = new RequestContext(
                requestId,
                correlationId,
                request.getMethod(),
                request.getRequestURI(),
                Instant.now()
        );

        try {

            PlatformRequestContextHolder.set(context);

            MDC.put("requestId", requestId);
            MDC.put("correlationId", correlationId);

            response.setHeader(
                    properties.getRequestId().getHeaderName(),
                    requestId
            );

            response.setHeader(
                    "X-Correlation-ID",
                    correlationId
            );

            filterChain.doFilter(request, response);

        } finally {

            PlatformRequestContextHolder.clear();

            MDC.remove("requestId");
            MDC.remove("correlationId");
        }
    }
}