
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.contract;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessageConsumer;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageTransportType;

/**
 * A transport-specific implementation of message consumption.
 */
public interface TransportMessageConsumer extends MessageConsumer {

    /**
     * Identifies the transport implemented by this consumer.
     */
    MessageTransportType transportType();
}
