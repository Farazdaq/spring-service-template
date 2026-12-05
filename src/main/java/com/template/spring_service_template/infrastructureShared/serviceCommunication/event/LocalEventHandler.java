
package com.template.spring_service_template.infrastructureShared.serviceCommunication.event;

/**
 * Handles a specific type of local domain event.
 *
 * @param <T> domain event type handled by this implementation
 */
public interface LocalEventHandler<T extends DomainEvent> {

    /**
     * Returns the exact event class handled by this component.
     */
    Class<T> eventType();

    /**
     * Executes the handler's business or application logic.
     */
    void handle(T event);
}
