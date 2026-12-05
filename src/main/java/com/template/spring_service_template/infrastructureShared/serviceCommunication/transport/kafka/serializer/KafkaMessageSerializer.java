
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.serializer;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageEnvelope;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;

import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Objects;

/**
 * Serializes platform message envelopes into Kafka JSON bytes.
 */
@Component
public class KafkaMessageSerializer {

    private final ObjectMapper objectMapper;

    public KafkaMessageSerializer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public <T extends PlatformMessage> byte[] serialize(
            MessageEnvelope<T> envelope
    ) {

        Objects.requireNonNull(
                envelope,
                "Message envelope is required"
        );

        KafkaMessageDocument document = new KafkaMessageDocument(
                envelope.messageType(),
                envelope.schemaVersion(),
                envelope.metadata(),
                envelope.headers().asMap(),
                envelope.payload()
        );

        try {
            return objectMapper.writeValueAsBytes(document);

        } catch (JacksonException exception) {

            throw new IllegalStateException(
                    "Failed to serialize Kafka message: "
                            + envelope.messageType(),
                    exception
            );
        }
    }
}
