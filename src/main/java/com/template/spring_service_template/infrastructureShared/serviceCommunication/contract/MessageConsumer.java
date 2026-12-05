
package com.template.spring_service_template.infrastructureShared.serviceCommunication.contract;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageEnvelope;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;

/**
 * Contract for consuming messages from a communication destination.
 *
 * Actual consumption is implemented by transport adapters.
 */
public interface MessageConsumer {

    /**
     * Registers a handler for a message destination and message type.
     *
     * @param destination destination to consume from
     * @param messageType logical message type
     * @param messageClass payload class
     * @param handler handler that processes the message
     */
    <T extends PlatformMessage> void subscribe(
            String destination,
            String messageType,
            Class<T> messageClass,
            MessageHandler<T> handler
    );

}
