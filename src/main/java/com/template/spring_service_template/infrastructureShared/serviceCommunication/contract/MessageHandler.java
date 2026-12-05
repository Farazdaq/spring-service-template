
package com.template.spring_service_template.infrastructureShared.serviceCommunication.contract;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageEnvelope;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;

/**
 * Processes a received platform message.
 *
 * @param <T> message payload type
 */
@FunctionalInterface
public interface MessageHandler<T extends PlatformMessage> {

    /**
     * Handles the received message.
     *
     * @param message received message envelope
     */
    void handle(MessageEnvelope<T> message);

}
