
package com.template.spring_service_template.infrastructureShared.serviceCommunication.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Metadata identifying a message and its origin.
 */
public record MessageMetadata(

        UUID messageId,

        String source,

        Instant occurredAt,

        String correlationId,

        String causationId,

        String tenantId

) {

    public MessageMetadata {

        if (messageId == null) {
            throw new IllegalArgumentException("Message ID is required");
        }

        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("Message source is required");
        }

        if (occurredAt == null) {
            throw new IllegalArgumentException(
                    "Message occurrence timestamp is required"
            );
        }
    }

    /**
     * Creates metadata for a new message.
     */
    public static MessageMetadata create(String source) {

        return new MessageMetadata(
                UUID.randomUUID(),
                source,
                Instant.now(),
                null,
                null,
                null
        );
    }
}
