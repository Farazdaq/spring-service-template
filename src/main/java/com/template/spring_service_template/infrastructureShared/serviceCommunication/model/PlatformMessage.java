
package com.template.spring_service_template.infrastructureShared.serviceCommunication.model;

/**
 * Base contract for messages exchanged between platform services.
 */
public interface PlatformMessage {

    /**
     * Returns the unique logical message type.
     *
     * Example: orders.order-created
     */
    String messageType();

    /**
     * Returns the message schema version.
     */
    int schemaVersion();
}
