
package com.template.spring_service_template.infrastructureShared.serviceCommunication.application;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.config.ServiceCommunicationProperties;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessageConsumer;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.event.EventRegistry;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.event.IntegrationEvent;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.event.IntegrationEventHandler;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageEnvelope;

import org.springframework.beans.factory.InitializingBean;

import java.util.Collection;
import java.util.Objects;

/**
 * Registers integration event handlers with the configured message consumer.
 *
 * The dispatcher connects incoming transport messages to application
 * integration event handlers.
 */
public class DefaultMessageDispatcher implements InitializingBean {

    private final MessageConsumer messageConsumer;
    private final EventRegistry eventRegistry;
    private final Collection<IntegrationEventHandler<?>> handlers;
    private final ServiceCommunicationProperties properties;

    public DefaultMessageDispatcher(
            MessageConsumer messageConsumer,
            EventRegistry eventRegistry,
            Collection<IntegrationEventHandler<?>> handlers,
            ServiceCommunicationProperties properties
    ) {
        this.messageConsumer = Objects.requireNonNull(
                messageConsumer,
                "Message consumer cannot be null."
        );

        this.eventRegistry = Objects.requireNonNull(
                eventRegistry,
                "Event registry cannot be null."
        );

        this.handlers = Objects.requireNonNull(
                handlers,
                "Integration event handlers cannot be null."
        );

        this.properties = Objects.requireNonNull(
                properties,
                "Service communication properties cannot be null."
        );
    }

    @Override
    public void afterPropertiesSet() {

        if (!properties.isEnabled()) {
            return;
        }

        for (IntegrationEventHandler<?> handler : handlers) {
            registerHandler(handler);
        }
    }

    /**
     * Registers one handler and subscribes it to its configured destination.
     */
    private <T extends IntegrationEvent> void registerHandler(
            IntegrationEventHandler<T> handler
    ) {
        Objects.requireNonNull(
                handler,
                "Integration event handler cannot be null."
        );

        String destination = handler.destination();
        String messageType = handler.messageType();
        int schemaVersion = handler.schemaVersion();
        Class<T> eventType = handler.eventType();

        if (destination == null || destination.isBlank()) {
            throw new IllegalArgumentException(
                    "Integration event handler destination cannot be blank."
            );
        }

        if (messageType == null || messageType.isBlank()) {
            throw new IllegalArgumentException(
                    "Integration event handler message type cannot be blank."
            );
        }

        if (schemaVersion < 1) {
            throw new IllegalArgumentException(
                    "Integration event schema version must be at least 1."
            );
        }

        Objects.requireNonNull(
                eventType,
                "Integration event handler class cannot be null."
        );

        eventRegistry.register(
                messageType,
                schemaVersion,
                eventType
        );

        messageConsumer.subscribe(
                destination,
                messageType,
                eventType,
                handler::handle
        );
    }
}
