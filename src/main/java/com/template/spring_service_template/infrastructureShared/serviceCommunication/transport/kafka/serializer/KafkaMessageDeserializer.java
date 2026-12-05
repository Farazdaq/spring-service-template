
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.serializer;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageEnvelope;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageHeaders;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageMetadata;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;

import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Objects;

/**
 * Deserializes Kafka JSON bytes into typed platform message envelopes.
 */
@Component
public class KafkaMessageDeserializer {

    private final ObjectMapper objectMapper;

    public KafkaMessageDeserializer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public <T extends PlatformMessage> MessageEnvelope<T> deserialize(
            byte[] data,
            Class<T> payloadType
    ) {

        Objects.requireNonNull(
                data,
                "Kafka message data is required"
        );

        Objects.requireNonNull(
                payloadType,
                "Payload type is required"
        );

        if (data.length == 0) {
            throw new IllegalArgumentException(
                    "Kafka message data cannot be empty"
            );
        }

        try {

            KafkaMessageDocument document = objectMapper.readValue(
                    data,
                    KafkaMessageDocument.class
            );

            validateDocument(document);

            T payload = objectMapper.convertValue(
                    document.payload(),
                    payloadType
            );

            Map<String, String> headerValues = document.headers() == null
                    ? Map.of()
                    : document.headers();

            return new MessageEnvelope<>(
                    document.messageType(),
                    document.schemaVersion(),
                    document.metadata(),
                    MessageHeaders.of(headerValues),
                    payload
            );

        } catch (JacksonException | IllegalArgumentException exception) {

            throw new IllegalStateException(
                    "Failed to deserialize Kafka message",
                    exception
            );
        }
    }

    private void validateDocument(KafkaMessageDocument document) {

        if (document == null) {
            throw new IllegalArgumentException(
                    "Kafka message document is required"
            );
        }

        if (document.messageType() == null
                || document.messageType().isBlank()) {
            throw new IllegalArgumentException(
                    "Kafka message type is required"
            );
        }

        if (document.schemaVersion() < 1) {
            throw new IllegalArgumentException(
                    "Invalid Kafka message schema version"
            );
        }

        Objects.requireNonNull(
                document.metadata(),
                "Kafka message metadata is required"
        );

        Objects.requireNonNull(
                document.payload(),
                "Kafka message payload is required"
        );
    }


    public String readMessageType(byte[] data) {

        Objects.requireNonNull(data, "Kafka message data is required");

        if (data.length == 0) {
            throw new IllegalArgumentException(
                    "Kafka message data cannot be empty"
            );
        }

        try {
            KafkaMessageDocument document = objectMapper.readValue(
                    data,
                    KafkaMessageDocument.class
            );

            if (document == null
                    || document.messageType() == null
                    || document.messageType().isBlank()) {
                throw new IllegalArgumentException(
                        "Kafka message type is missing"
                );
            }

            return document.messageType();

        } catch (JacksonException exception) {
            throw new IllegalStateException(
                    "Failed to read Kafka message type",
                    exception
            );
        }
    }

}
