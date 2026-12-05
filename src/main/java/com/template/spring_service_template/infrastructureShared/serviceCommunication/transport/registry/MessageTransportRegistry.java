
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.registry;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageTransportType;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.contract.TransportMessageConsumer;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.contract.TransportMessagePublisher;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Registry of available message transport adapters.
 *
 * Maintains one publisher and one consumer implementation
 * for each supported transport type.
 */
public class MessageTransportRegistry {

    private final Map<MessageTransportType, TransportMessagePublisher> publishers =
            new EnumMap<>(MessageTransportType.class);

    private final Map<MessageTransportType, TransportMessageConsumer> consumers =
            new EnumMap<>(MessageTransportType.class);

    public MessageTransportRegistry(
            List<TransportMessagePublisher> publishers,
            List<TransportMessageConsumer> consumers
    ) {
        registerPublishers(publishers);
        registerConsumers(consumers);
    }

    /**
     * Registers available publisher adapters.
     */
    private void registerPublishers(
            List<TransportMessagePublisher> transportPublishers
    ) {
        for (TransportMessagePublisher publisher : transportPublishers) {

            Objects.requireNonNull(publisher, "Transport publisher is required");

            MessageTransportType type = Objects.requireNonNull(
                    publisher.transportType(),
                    "Publisher transport type is required"
            );

            TransportMessagePublisher existing = this.publishers.putIfAbsent(
                    type,
                    publisher
            );

            if (existing != null) {
                throw new IllegalStateException(
                        "Multiple message publishers registered for transport: " + type
                );
            }
        }
    }

    /**
     * Registers available consumer adapters.
     */
    private void registerConsumers(
            List<TransportMessageConsumer> transportConsumers
    ) {
        for (TransportMessageConsumer consumer : transportConsumers) {

            Objects.requireNonNull(consumer, "Transport consumer is required");

            MessageTransportType type = Objects.requireNonNull(
                    consumer.transportType(),
                    "Consumer transport type is required"
            );

            TransportMessageConsumer existing = this.consumers.putIfAbsent(
                    type,
                    consumer
            );

            if (existing != null) {
                throw new IllegalStateException(
                        "Multiple message consumers registered for transport: " + type
                );
            }
        }
    }

    /**
     * Returns the publisher for the requested transport.
     *
     * Throws an exception if no publisher is registered.
     */
    public TransportMessagePublisher requirePublisher(
            MessageTransportType transportType
    ) {
        Objects.requireNonNull(
                transportType,
                "Transport type is required"
        );

        TransportMessagePublisher publisher = publishers.get(transportType);

        if (publisher == null) {
            throw new IllegalStateException(
                    "No message publisher registered for transport: " + transportType
            );
        }

        return publisher;
    }

    /**
     * Returns the consumer for the requested transport.
     *
     * Throws an exception if no consumer is registered.
     */
    public TransportMessageConsumer requireConsumer(
            MessageTransportType transportType
    ) {
        Objects.requireNonNull(
                transportType,
                "Transport type is required"
        );

        TransportMessageConsumer consumer = consumers.get(transportType);

        if (consumer == null) {
            throw new IllegalStateException(
                    "No message consumer registered for transport: " + transportType
            );
        }

        return consumer;
    }

    /**
     * Checks whether a publisher exists for the requested transport.
     */
    public boolean hasPublisher(MessageTransportType transportType) {
        return publishers.containsKey(transportType);
    }

    /**
     * Checks whether a consumer exists for the requested transport.
     */
    public boolean hasConsumer(MessageTransportType transportType) {
        return consumers.containsKey(transportType);
    }

    /**
     * Returns the number of registered publisher adapters.
     */
    public int publisherCount() {
        return publishers.size();
    }

    /**
     * Returns the number of registered consumer adapters.
     */
    public int consumerCount() {
        return consumers.size();
    }
}
