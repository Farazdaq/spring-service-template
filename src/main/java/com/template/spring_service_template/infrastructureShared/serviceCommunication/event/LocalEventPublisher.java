
package com.template.spring_service_template.infrastructureShared.serviceCommunication.event;

/**
 * Publishes domain events inside the current application process.
 *
 * This publisher does not send messages to Kafka, RabbitMQ,
 * or remote services.
 */
public interface LocalEventPublisher {

    /**
     * Publishes a domain event to its registered local handlers.
     *
     * Dispatch is synchronous. Handler exceptions propagate
     * to the caller.
     *
     * @param event domain event to publish
     */
    void publish(DomainEvent event);
}
