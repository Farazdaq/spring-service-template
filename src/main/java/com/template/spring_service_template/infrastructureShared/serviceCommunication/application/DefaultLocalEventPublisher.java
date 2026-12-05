
package com.template.spring_service_template.infrastructureShared.serviceCommunication.application;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.event.DomainEvent;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.event.LocalEventHandler;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.event.LocalEventPublisher;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DefaultLocalEventPublisher implements LocalEventPublisher {

    private final Map<Class<? extends DomainEvent>,
            List<LocalEventHandler<? extends DomainEvent>>> handlers;

    public DefaultLocalEventPublisher(
            Collection<LocalEventHandler<?>> registeredHandlers
    ) {
        Map<Class<? extends DomainEvent>,
                List<LocalEventHandler<? extends DomainEvent>>> registry =
                new LinkedHashMap<>();

        for (LocalEventHandler<?> handler : registeredHandlers) {

            if (handler == null) {
                throw new IllegalArgumentException(
                        "Local event handler cannot be null."
                );
            }

            Class<?> eventType = handler.eventType();

            if (eventType == null) {
                throw new IllegalArgumentException(
                        "Local event handler event type cannot be null."
                );
            }

            if (!DomainEvent.class.isAssignableFrom(eventType)) {
                throw new IllegalArgumentException(
                        "Handler event type must implement DomainEvent."
                );
            }

            @SuppressWarnings("unchecked")
            Class<? extends DomainEvent> domainEventType =
                    (Class<? extends DomainEvent>) eventType;

            registry.computeIfAbsent(
                    domainEventType,
                    ignored -> new ArrayList<>()
            ).add(handler);
        }

        Map<Class<? extends DomainEvent>,
                List<LocalEventHandler<? extends DomainEvent>>> immutableRegistry =
                new LinkedHashMap<>();

        registry.forEach((eventType, eventHandlers) ->
                immutableRegistry.put(
                        eventType,
                        List.copyOf(eventHandlers)
                )
        );

        this.handlers = Map.copyOf(immutableRegistry);
    }

    /**
     * Publishes an event to all handlers registered for its exact class.
     *
     * If no handler is registered, publishing is a no-op.
     * If a handler throws an exception, dispatch stops and the
     * exception propagates to the caller.
     */
    @Override
    public void publish(DomainEvent event) {

        if (event == null) {
            throw new IllegalArgumentException(
                    "Domain event cannot be null."
            );
        }

        List<LocalEventHandler<? extends DomainEvent>> eventHandlers =
                handlers.get(event.getClass());

        if (eventHandlers == null || eventHandlers.isEmpty()) {
            return;
        }

        for (LocalEventHandler<? extends DomainEvent> handler : eventHandlers) {
            invokeHandler(handler, event);
        }
    }

    /**
     * Invokes a handler after the registry has matched its event class.
     */
    private <T extends DomainEvent> void invokeHandler(
            LocalEventHandler<T> handler,
            DomainEvent event
    ) {
        @SuppressWarnings("unchecked")
        T typedEvent = (T) event;

        handler.handle(typedEvent);
    }
}
