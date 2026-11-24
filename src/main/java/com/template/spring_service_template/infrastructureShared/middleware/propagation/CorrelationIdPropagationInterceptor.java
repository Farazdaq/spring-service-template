
package com.template.spring_service_template.infrastructureShared.middleware.propagation;

import com.template.spring_service_template.infrastructureShared.middleware.context.PlatformRequestContextHolder;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

public class CorrelationIdPropagationInterceptor
        implements ClientHttpRequestInterceptor {

    private static final String CORRELATION_ID_HEADER =
            "X-Correlation-ID";

    @Override
    public ClientHttpResponse intercept(
            HttpRequest request,
            byte[] body,
            ClientHttpRequestExecution execution
    ) throws IOException {

        // Read the correlation ID from the current incoming request context.
        String correlationId =
                PlatformRequestContextHolder.getCorrelationId();

        // Propagate it to the downstream service.
        if (correlationId != null && !correlationId.isBlank()) {
            request.getHeaders().set(
                    CORRELATION_ID_HEADER,
                    correlationId
            );
        }

        // Continue the outgoing HTTP request.
        return execution.execute(request, body);
    }
}
