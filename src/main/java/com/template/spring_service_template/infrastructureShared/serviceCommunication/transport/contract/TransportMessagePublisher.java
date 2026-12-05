
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.contract;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessagePublisher;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageTransportType;

/**
 * A transport-specific implementation of message publishing.
 */
public interface TransportMessagePublisher extends MessagePublisher {

    /**
     * Identifies the transport implemented by this publisher.
     */
    MessageTransportType transportType();
}
