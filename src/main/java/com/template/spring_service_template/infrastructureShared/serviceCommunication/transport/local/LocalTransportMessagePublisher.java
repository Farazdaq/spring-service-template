
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.local;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageEnvelope;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageResult;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageTransportType;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.contract.TransportMessagePublisher;

import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Local in-memory implementation of the transport message publisher.
 */
@Component
public class LocalTransportMessagePublisher implements TransportMessagePublisher {

    private final LocalMessageBroker broker;

    public LocalTransportMessagePublisher(LocalMessageBroker broker) {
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
    public <T extends PlatformMessage> MessageResult publish(
            String destination,
            MessageEnvelope<T> message
    ) {
        Objects.requireNonNull(message, "Message envelope is required");

        try {
            broker.publish(destination, message);

            return MessageResult.accepted(
                    message.metadata().messageId(),
                    destination,
                    MessageTransportType.LOCAL
            );

        } catch (RuntimeException exception) {

            return MessageResult.rejected(
                    message.metadata().messageId(),
                    destination,
                    MessageTransportType.LOCAL,
                    exception.getMessage() == null
                            ? "Local message delivery failed"
                            : exception.getMessage()
            );
        }
    }
}
