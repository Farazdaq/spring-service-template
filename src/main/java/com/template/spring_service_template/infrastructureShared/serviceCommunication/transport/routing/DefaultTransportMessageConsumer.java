
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.routing;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.config.ServiceCommunicationProperties;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessageConsumer;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessageHandler;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageTransportType;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.registry.MessageTransportRegistry;

import java.util.Objects;

/**
 * Routes message subscriptions to the configured event transport consumer.
 */
public class DefaultTransportMessageConsumer implements MessageConsumer {

    private final MessageTransportRegistry registry;
    private final ServiceCommunicationProperties properties;

    public DefaultTransportMessageConsumer(
            MessageTransportRegistry registry,
            ServiceCommunicationProperties properties
    ) {
        this.registry = Objects.requireNonNull(registry);
        this.properties = Objects.requireNonNull(properties);
    }

    @Override
    public <T extends PlatformMessage> void subscribe(
            String destination,
            String messageType,
            Class<T> messageClass,
            MessageHandler<T> handler
    ) {
        MessageTransportType transportType =
                properties.getEventTransport();

        registry
                .requireConsumer(transportType)
                .subscribe(
                        destination,
                        messageType,
                        messageClass,
                        handler
                );
    }
}
