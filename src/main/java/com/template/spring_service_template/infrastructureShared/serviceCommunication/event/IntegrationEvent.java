
package com.template.spring_service_template.infrastructureShared.serviceCommunication.event;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;

/**
 * Represents a versioned event contract intended for communication
 * between independently deployable services.
 *
 * Integration events should contain stable, serializable data.
 * They should not expose internal domain entities or persistence objects.
 */
public interface IntegrationEvent extends DomainEvent, PlatformMessage {
}
