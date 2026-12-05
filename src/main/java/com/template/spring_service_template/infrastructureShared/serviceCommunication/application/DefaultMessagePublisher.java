
package com.template.spring_service_template.infrastructureShared.serviceCommunication.application;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.config.ServiceCommunicationProperties;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessagePublisher;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.event.IntegrationEvent;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.event.IntegrationEventPublisher;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageEnvelope;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageMetadata;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageResult;

import java.util.Objects;

/**
 * Default implementation of the application-facing integration event publisher.
 *
 * Creates a message envelope and delegates actual publishing to
 * the configured transport implementation.
 */
public class DefaultMessagePublisher implements IntegrationEventPublisher {

    private final MessagePublisher transportPublisher;
    private final ServiceCommunicationProperties properties;

    public DefaultMessagePublisher(
            MessagePublisher transportPublisher,
            ServiceCommunicationProperties properties
    ) {
        this.transportPublisher = Objects.requireNonNull(
                transportPublisher,
                "Transport publisher cannot be null."
        );

        this.properties = Objects.requireNonNull(
                properties,
                "Service communication properties cannot be null."
        );
    }

    @Override
    public MessageResult publish(
            String destination,
            IntegrationEvent event
    ) {
        if (!properties.isEnabled()) {
            throw new IllegalStateException(
                    "Service communication is disabled."
            );
        }

        if (destination == null || destination.isBlank()) {
            throw new IllegalArgumentException(
                    "Destination cannot be null or blank."
            );
        }

        Objects.requireNonNull(
                event,
                "Integration event cannot be null."
        );

        MessageMetadata metadata = MessageMetadata.create(
                properties.getServiceName()
        );

        MessageEnvelope<IntegrationEvent> envelope =
                MessageEnvelope.create(event, properties.getServiceName());

        // Use the metadata created by MessageEnvelope.create().
        // The envelope carries the source service and event identity.
        return transportPublisher.publish(destination, envelope);
    }
}
