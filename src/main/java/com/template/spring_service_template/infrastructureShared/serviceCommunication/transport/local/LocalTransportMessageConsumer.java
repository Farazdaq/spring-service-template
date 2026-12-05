
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.local;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessageConsumer;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessageHandler;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageTransportType;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.contract.TransportMessageConsumer;

import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Local in-memory implementation of the transport message consumer.
 */
@Component
public class LocalTransportMessageConsumer implements TransportMessageConsumer {

    private final LocalMessageBroker broker;

    public LocalTransportMessageConsumer(LocalMessageBroker broker) {
        this.broker = Objects.requireNonNull(
                broker,
                "Local message broker is required"
        );
    }

    @Override
    public MessageTransportType transportType() {
        return MessageTransportType.LOCAL;
    }

    @Override
    public <T extends PlatformMessage> void subscribe(
            String destination,
            String messageType,
            Class<T> messageClass,
            MessageHandler<T> handler
    ) {
        broker.subscribe(
                destination,
                messageType,
                messageClass,
                handler
        );
    }
}
