
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.serializer;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageMetadata;

import java.util.Map;

/**
 * JSON representation of a platform message for Kafka transport.
 */
public record KafkaMessageDocument(
        String messageType,
        int schemaVersion,
        MessageMetadata metadata,
        Map<String, String> headers,
        Object payload
) {
}
