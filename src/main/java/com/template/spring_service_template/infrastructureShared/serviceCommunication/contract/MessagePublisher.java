
package com.template.spring_service_template.infrastructureShared.serviceCommunication.contract;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageEnvelope;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageResult;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;

/**
 * Publishes messages through the configured communication transport.
 *
 * Implementations may use Kafka, RabbitMQ, local events,
 * or another supported messaging mechanism.
 */
public interface MessagePublisher {

    /**
     * Publishes a message to the specified destination.
     *
     * @param destination destination name, such as a topic or exchange
     * @param message message envelope
     * @return publishing result
     */
    <T extends PlatformMessage> MessageResult publish(
            String destination,
            MessageEnvelope<T> message
    );

}
