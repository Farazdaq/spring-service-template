
package com.template.spring_service_template.infrastructureShared.serviceCommunication.event;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageEnvelope;

/**
 * Handles integration events received from a communication transport.
 *
 * @param <T> integration event type
 */
public interface IntegrationEventHandler<T extends IntegrationEvent> {

    /**
     * Returns the destination from which this handler receives events.
     */
    String destination();

    /**
     * Returns the integration event message type.
     */
    String messageType();

    /**
     * Returns the supported schema version.
     */
    int schemaVersion();

    /**
     * Returns the Java class representing the event payload.
     */
    Class<T> eventType();

    /**
     * Handles the received integration event.
     */
    void handle(MessageEnvelope<T> message);
}
