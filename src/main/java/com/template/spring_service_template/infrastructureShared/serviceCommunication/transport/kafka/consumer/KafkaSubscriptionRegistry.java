
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.consumer;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessageHandler;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageEnvelope;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.serializer.KafkaMessageDeserializer;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
@ConditionalOnProperty(
        prefix = "platform.communication.kafka",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class KafkaSubscriptionRegistry {

    private final ConcurrentMap<
            String,
            ConcurrentMap<String, Subscription<?>>
            > subscriptions = new ConcurrentHashMap<>();

    public <T extends PlatformMessage> void register(
            String topic,
            String messageType,
            Class<T> messageClass,
            MessageHandler<T> handler
    ) {

        Objects.requireNonNull(topic, "Topic is required");
        Objects.requireNonNull(messageClass, "Message class is required");
        Objects.requireNonNull(handler, "Message handler is required");

        if (topic.isBlank() || messageType == null || messageType.isBlank()) {
            throw new IllegalArgumentException(
                    "Topic and message type are required"
            );
        }

        ConcurrentMap<String, Subscription<?>> topicSubscriptions =
                subscriptions.computeIfAbsent(
                        topic,
                        ignored -> new ConcurrentHashMap<>()
                );

        topicSubscriptions.compute(messageType, (key, existing) -> {

            if (existing == null) {
                return new Subscription<>(messageClass, handler);
            }

            if (!existing.messageClass().equals(messageClass)) {
                throw new IllegalStateException(
                        "Conflicting payload classes registered for message type: "
                                + messageType
                );
            }

            existing.addHandler(handler);

            return existing;
        });
    }

    public void dispatch(
            String topic,
            byte[] data,
            KafkaMessageDeserializer deserializer
    ) {

        String messageType = deserializer.readMessageType(data);

        ConcurrentMap<String, Subscription<?>> topicSubscriptions =
                subscriptions.get(topic);

        if (topicSubscriptions == null) {
            throw new IllegalStateException(
                    "No Kafka subscriptions registered for topic: " + topic
            );
        }

        Subscription<?> subscription =
                topicSubscriptions.get(messageType);

        if (subscription == null) {
            throw new IllegalStateException(
                    "No handler registered for message type: " + messageType
            );
        }

        subscription.dispatch(data, deserializer);
    }

    private static final class Subscription<T extends PlatformMessage> {

        private final Class<T> messageClass;

        private final CopyOnWriteArrayList<MessageHandler<T>> handlers =
                new CopyOnWriteArrayList<>();

        private Subscription(
                Class<T> messageClass,
                MessageHandler<T> handler
        ) {
            this.messageClass = messageClass;
            this.handlers.add(handler);
        }

        private Class<T> messageClass() {
            return messageClass;
        }

        @SuppressWarnings("unchecked")
        private void addHandler(MessageHandler<?> handler) {
            handlers.add((MessageHandler<T>) handler);
        }

        private void dispatch(
                byte[] data,
                KafkaMessageDeserializer deserializer
        ) {

            MessageEnvelope<T> envelope =
                    deserializer.deserialize(data, messageClass);

            for (MessageHandler<T> handler : handlers) {
                handler.handle(envelope);
            }
        }
    }
}
