
package com.template.spring_service_template.infrastructureShared.serviceCommunication.model;

import java.util.Objects;

/**
 * Standard envelope carrying a platform message.
 *
 * @param <T> platform message payload type
 */
public record MessageEnvelope<T extends PlatformMessage>(

        String messageType,

        int schemaVersion,

        MessageMetadata metadata,

        MessageHeaders headers,

        T payload

) {

    public MessageEnvelope {

        if (messageType == null || messageType.isBlank()) {
            throw new IllegalArgumentException("Message type is required");
        }

        if (schemaVersion < 1) {
            throw new IllegalArgumentException(
                    "Schema version must be greater than zero"
            );
        }

        Objects.requireNonNull(metadata, "Message metadata is required");
        Objects.requireNonNull(payload, "Message payload is required");

        if (headers == null) {
            headers = MessageHeaders.empty();
        }

        if (!messageType.equals(payload.messageType())) {
            throw new IllegalArgumentException(
                    "Envelope message type does not match payload type"
            );
        }

        if (schemaVersion != payload.schemaVersion()) {
            throw new IllegalArgumentException(
                    "Envelope schema version does not match payload version"
            );
        }
    }

    /**
     * Creates a new envelope around a platform message.
     */
    public static <T extends PlatformMessage> MessageEnvelope<T> create(
            T payload,
            String source
    ) {

        Objects.requireNonNull(payload, "Message payload is required");

        return new MessageEnvelope<>(
                payload.messageType(),
                payload.schemaVersion(),
                MessageMetadata.create(source),
                MessageHeaders.empty(),
                payload
        );
    }
}
