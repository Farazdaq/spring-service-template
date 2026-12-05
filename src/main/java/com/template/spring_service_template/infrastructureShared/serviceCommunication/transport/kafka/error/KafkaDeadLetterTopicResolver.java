
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.error;

import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class KafkaDeadLetterTopicResolver {

    private final KafkaErrorProperties properties;

    public KafkaDeadLetterTopicResolver(KafkaErrorProperties properties) {
        this.properties = properties;
    }

    public String resolve(String originalTopic) {

        Objects.requireNonNull(
                originalTopic,
                "Original Kafka topic is required"
        );

        if (originalTopic.isBlank()) {
            throw new IllegalArgumentException(
                    "Original Kafka topic cannot be blank"
            );
        }

        if (!properties.isDeadLetterEnabled()) {
            throw new IllegalStateException(
                    "Kafka dead-letter handling is disabled"
            );
        }

        String suffix = properties.getDeadLetterSuffix();

        if (suffix == null || suffix.isBlank()) {
            throw new IllegalStateException(
                    "Kafka dead-letter topic suffix is required"
            );
        }

        return originalTopic + suffix;
    }
}
