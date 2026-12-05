
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.config;

import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.regex.Pattern;

@Component
public class KafkaTopicResolver {

    private static final Pattern VALID_TOPIC =
            Pattern.compile("[a-zA-Z0-9._-]+");

    private static final int MAX_TOPIC_LENGTH = 249;

    private final KafkaTransportProperties properties;

    public KafkaTopicResolver(KafkaTransportProperties properties) {
        this.properties = properties;
    }

    public String resolve(String destination) {

        Objects.requireNonNull(destination, "Kafka destination is required");

        if (destination.isBlank()) {
            throw new IllegalArgumentException(
                    "Kafka destination cannot be blank"
            );
        }

        String topic = properties.getTopicPrefix() + destination;

        if (topic.length() > MAX_TOPIC_LENGTH) {
            throw new IllegalArgumentException(
                    "Kafka topic exceeds maximum length of "
                            + MAX_TOPIC_LENGTH
            );
        }

        if (!VALID_TOPIC.matcher(topic).matches()) {
            throw new IllegalArgumentException(
                    "Invalid Kafka topic name: " + topic
            );
        }

        if (topic.equals(".") || topic.equals("..")) {
            throw new IllegalArgumentException(
                    "Kafka topic cannot be '.' or '..'"
            );
        }

        return topic;
    }
}
