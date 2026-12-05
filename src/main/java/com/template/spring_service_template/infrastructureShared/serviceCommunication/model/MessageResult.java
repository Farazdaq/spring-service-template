
package com.template.spring_service_template.infrastructureShared.serviceCommunication.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Result of a message publishing operation.
 */
public record MessageResult(

        UUID messageId,

        String destination,

        MessageTransportType transport,

        Status status,

        Instant completedAt,

        String detail

) {

    public MessageResult {

        Objects.requireNonNull(messageId, "Message ID is required");
        Objects.requireNonNull(transport, "Transport is required");
        Objects.requireNonNull(status, "Message status is required");
        Objects.requireNonNull(completedAt, "Completion timestamp is required");

        if (destination == null || destination.isBlank()) {
            throw new IllegalArgumentException("Destination is required");
        }
    }

    public enum Status {
        ACCEPTED,
        REJECTED
    }

    public static MessageResult accepted(
            UUID messageId,
            String destination,
            MessageTransportType transport
    ) {

        return new MessageResult(
                messageId,
                destination,
                transport,
                Status.ACCEPTED,
                Instant.now(),
                null
        );
    }

    public static MessageResult rejected(
            UUID messageId,
            String destination,
            MessageTransportType transport,
            String detail
    ) {

        return new MessageResult(
                messageId,
                destination,
                transport,
                Status.REJECTED,
                Instant.now(),
                detail
        );
    }
}
