
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.routing;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.config.ServiceCommunicationProperties;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessagePublisher;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageEnvelope;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageResult;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageTransportType;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.registry.MessageTransportRegistry;

import java.util.Objects;

/**
 * Routes messages to the configured event transport publisher.
 */
public class DefaultTransportMessagePublisher implements MessagePublisher {

    private final MessageTransportRegistry registry;
    private final ServiceCommunicationProperties properties;

    public DefaultTransportMessagePublisher(
            MessageTransportRegistry registry,
            ServiceCommunicationProperties properties
    ) {
        this.registry = Objects.requireNonNull(registry);
        this.properties = Objects.requireNonNull(properties);
    }

    @Override
    public <T extends PlatformMessage> MessageResult publish(
            String destination,
            MessageEnvelope<T> message
    ) {
        MessageTransportType transportType =
                properties.getEventTransport();

        return registry
                .requirePublisher(transportType)
                .publish(destination, message);
    }
}
