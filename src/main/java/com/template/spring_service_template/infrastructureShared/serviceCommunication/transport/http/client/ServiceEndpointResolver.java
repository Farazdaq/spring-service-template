
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.http.client;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.config.ServiceCommunicationProperties;

import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Objects;

@Component
public class ServiceEndpointResolver {

    private final ServiceCommunicationProperties properties;

    public ServiceEndpointResolver(
            ServiceCommunicationProperties properties
    ) {
        this.properties = properties;
    }

    public URI resolve(String service, String operation) {

        if (service == null || service.isBlank()) {
            throw new IllegalArgumentException(
                    "Service name must not be blank."
            );
        }

        if (operation == null || operation.isBlank()) {
            throw new IllegalArgumentException(
                    "Operation path must not be blank."
            );
        }

        String baseUrl = properties.getServices().get(service);

        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalStateException(
                    "No endpoint configured for service: " + service
            );
        }

        URI baseUri;

        try {
            baseUri = URI.create(baseUrl.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Invalid base URL configured for service: " + service,
                    exception
            );
        }

        if (!baseUri.isAbsolute()
                || baseUri.getHost() == null
                || !("http".equalsIgnoreCase(baseUri.getScheme())
                || "https".equalsIgnoreCase(baseUri.getScheme()))) {
            throw new IllegalStateException(
                    "Service endpoint must be an absolute HTTP or HTTPS URL: "
                            + service
            );
        }

        String path = operation.trim();

        URI operationUri;

        try {
            operationUri = URI.create(path);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Invalid operation path: " + operation,
                    exception
            );
        }

        if (operationUri.isAbsolute()
                || operationUri.getRawAuthority() != null
                || path.startsWith("//")
                || path.contains("\\")) {
            throw new IllegalArgumentException(
                    "Operation must be a relative HTTP path: " + operation
            );
        }

        String normalizedPath = operationUri.getPath();

        if (normalizedPath == null || normalizedPath.isBlank()) {
            throw new IllegalArgumentException(
                    "Operation must contain a path."
            );
        }

        for (String segment : normalizedPath.split("/")) {
            if ("..".equals(segment) || ".".equals(segment)) {
                throw new IllegalArgumentException(
                        "Operation path must not contain traversal segments."
                );
            }
        }

        String base = baseUrl.trim().replaceAll("/+$", "");
        String relativePath = path.startsWith("/") ? path : "/" + path;

        return URI.create(base + relativePath);
    }
}
