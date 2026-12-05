
package com.template.spring_service_template.infrastructureShared.serviceCommunication.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Immutable additional headers attached to a platform message.
 */
public final class MessageHeaders {

    private final Map<String, String> values;

    public MessageHeaders(Map<String, String> values) {

        if (values == null) {
            this.values = Map.of();
            return;
        }

        Map<String, String> copy = new LinkedHashMap<>();

        values.forEach((key, value) -> {

            if (key == null || key.isBlank()) {
                throw new IllegalArgumentException(
                        "Message header name cannot be blank"
                );
            }

            if (value == null) {
                throw new IllegalArgumentException(
                        "Message header value cannot be null"
                );
            }

            copy.put(key, value);
        });

        this.values = Collections.unmodifiableMap(copy);
    }

    public static MessageHeaders empty() {
        return new MessageHeaders(Map.of());
    }

    public static MessageHeaders of(Map<String, String> values) {
        return new MessageHeaders(values);
    }

    public String get(String key) {
        return values.get(key);
    }

    public boolean contains(String key) {
        return values.containsKey(key);
    }

    public Map<String, String> asMap() {
        return values;
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }
}
