
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.local;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessageHandler;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageEnvelope;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In-memory broker for integration messages inside the current application.
 *
 * Messages are routed using destination and logical message type.
 * Every matching subscriber receives the message.
 */
@Component
public class LocalMessageBroker {

    private final ConcurrentHashMap<SubscriptionKey, CopyOnWriteArrayList<Subscription<?>>>
            subscriptions = new ConcurrentHashMap<>();

    /**
     * Registers a message handler.
     */
    public <T extends PlatformMessage> void subscribe(
            String destination,
            String messageType,
            Class<T> messageClass,
            MessageHandler<T> handler
    ) {
        validateDestination(destination);
        validateMessageType(messageType);

        Objects.requireNonNull(messageClass, "Message class is required");
        Objects.requireNonNull(handler, "Message handler is required");

        SubscriptionKey key = new SubscriptionKey(destination, messageType);

        Subscription<T> subscription = new Subscription<>(
                messageClass,
                handler
        );

        subscriptions.computeIfAbsent(
                key,
                ignored -> new CopyOnWriteArrayList<>()
        ).add(subscription);
    }

    /**
     * Dispatches a message to all matching subscribers.
     *
     * @return number of subscribers that received the message
     */
    public <T extends PlatformMessage> int publish(
            String destination,
            MessageEnvelope<T> message
    ) {
        validateDestination(destination);
        Objects.requireNonNull(message, "Message envelope is required");

        SubscriptionKey key = new SubscriptionKey(
                destination,
                message.messageType()
        );

        List<Subscription<?>> matchingSubscriptions =
                subscriptions.get(key);

        if (matchingSubscriptions == null || matchingSubscriptions.isEmpty()) {
            return 0;
        }

        AtomicInteger deliveredCount = new AtomicInteger();

        for (Subscription<?> subscription : matchingSubscriptions) {
            subscription.dispatch(message);
            deliveredCount.incrementAndGet();
        }

        return deliveredCount.get();
    }

    /**
     * Returns the number of registered subscriptions for a destination
     * and message type.
     */
    public int subscriptionCount(
            String destination,
            String messageType
    ) {
        validateDestination(destination);
        validateMessageType(messageType);

        List<Subscription<?>> matchingSubscriptions = subscriptions.get(
                new SubscriptionKey(destination, messageType)
        );

        return matchingSubscriptions == null
                ? 0
                : matchingSubscriptions.size();
    }

    private void validateDestination(String destination) {
        if (destination == null || destination.isBlank()) {
            throw new IllegalArgumentException(
                    "Message destination is required"
            );
        }
    }

    private void validateMessageType(String messageType) {
        if (messageType == null || messageType.isBlank()) {
            throw new IllegalArgumentException(
                    "Message type is required"
            );
        }
    }

    private record SubscriptionKey(
            String destination,
            String messageType
    ) {
    }

    /**
     * Type-safe subscription wrapper.
     */
    private static final class Subscription<T extends PlatformMessage> {

        private final Class<T> messageClass;
        private final MessageHandler<T> handler;

        private Subscription(
                Class<T> messageClass,
                MessageHandler<T> handler
        ) {
            this.messageClass = messageClass;
            this.handler = handler;
        }

        private void dispatch(MessageEnvelope<?> message) {
            Object payload = message.payload();

            if (!messageClass.isInstance(payload)) {
                throw new IllegalArgumentException(
                        "Received payload type does not match subscription type. Expected: "
                                + messageClass.getName()
                                + ", received: "
                                + (payload == null
                                ? "null"
                                : payload.getClass().getName())
                );
            }

            T typedPayload = messageClass.cast(payload);

            MessageEnvelope<T> typedEnvelope = new MessageEnvelope<>(
                    message.messageType(),
                    message.schemaVersion(),
                    message.metadata(),
                    message.headers(),
                    typedPayload
            );

            handler.handle(typedEnvelope);
        }
    }
}
