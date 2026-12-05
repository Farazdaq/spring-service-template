
package com.template.spring_service_template.infrastructureShared.serviceCommunication.event;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageResult;

/**
 * Application-facing contract for publishing integration events.
 *
 * Business services should depend on this abstraction rather than
 * directly constructing message envelopes or using transport adapters.
 */
public interface IntegrationEventPublisher {

    /**
     * Publishes an integration event to the specified destination.
     *
     * @param destination topic, exchange, or other transport destination
     * @param event integration event to publish
     * @return result of the transport publishing operation
     */
    MessageResult publish(
            String destination,
            IntegrationEvent event
    );
}
