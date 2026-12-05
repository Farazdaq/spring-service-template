
package com.template.spring_service_template.infrastructureShared.serviceCommunication.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a business event that occurred inside a service's domain.
 *
 * Domain events are primarily intended for internal application
 * and domain logic. They are not automatically published to other services.
 */
public interface DomainEvent {

    /**
     * Unique identifier for this event occurrence.
     */
    UUID eventId();

    /**
     * Time at which the business event occurred.
     */
    Instant occurredAt();
}
