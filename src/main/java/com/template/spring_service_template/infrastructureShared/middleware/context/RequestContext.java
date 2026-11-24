package com.template.spring_service_template.infrastructureShared.middleware.context;

import java.time.Instant;

public record RequestContext(
        String requestId,
        String correlationId,
        String method,
        String requestUri,
        Instant startedAt
) {
}