
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.consumer;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessageHandler;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageTransportType;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.contract.TransportMessageConsumer;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.config.KafkaTopicResolver;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.serializer.KafkaMessageDeserializer;

import jakarta.annotation.PreDestroy;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.MessageListener;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
@ConditionalOnProperty(
        prefix = "platform.communication.kafka",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class KafkaTransportMessageConsumer
        implements TransportMessageConsumer {

    private final ConsumerFactory<String, byte[]> consumerFactory;
    private final KafkaSubscriptionRegistry subscriptionRegistry;
    private final KafkaMessageDeserializer deserializer;
    private final KafkaTopicResolver topicResolver;
    private final ObjectProvider<CommonErrorHandler> errorHandlerProvider;

    private final ConcurrentMap<
            String,
            ConcurrentMessageListenerContainer<String, byte[]>
            > containers = new ConcurrentHashMap<>();

    public KafkaTransportMessageConsumer(
            ConsumerFactory<String, byte[]> consumerFactory,
            KafkaSubscriptionRegistry subscriptionRegistry,
            KafkaMessageDeserializer deserializer,
            KafkaTopicResolver topicResolver,
            ObjectProvider<CommonErrorHandler> errorHandlerProvider
    ) {
        this.consumerFactory = consumerFactory;
        this.subscriptionRegistry = subscriptionRegistry;
        this.deserializer = deserializer;
        this.topicResolver = topicResolver;
        this.errorHandlerProvider = errorHandlerProvider;
    }

    @Override
    public MessageTransportType transportType() {
        return MessageTransportType.KAFKA;
    }

    @Override
    public <T extends PlatformMessage> void subscribe(
            String destination,
            String messageType,
            Class<T> messageClass,
            MessageHandler<T> handler
    ) {

        Objects.requireNonNull(messageClass, "Message class is required");
        Objects.requireNonNull(handler, "Message handler is required");

        String topic = topicResolver.resolve(destination);

        subscriptionRegistry.register(
                topic,
                messageType,
                messageClass,
                handler
        );

        containers.computeIfAbsent(
                topic,
                this::createAndStartContainer
        );
    }

    private ConcurrentMessageListenerContainer<String, byte[]>
    createAndStartContainer(String topic) {

        ContainerProperties containerProperties =
                new ContainerProperties(topic);

        containerProperties.setAckMode(
                ContainerProperties.AckMode.RECORD
        );

        ConcurrentMessageListenerContainer<String, byte[]> container =
                new ConcurrentMessageListenerContainer<>(
                        consumerFactory,
                        containerProperties
                );

        CommonErrorHandler errorHandler =
                errorHandlerProvider.getIfAvailable();

        if (errorHandler != null) {
            container.setCommonErrorHandler(errorHandler);
        }

        MessageListener<String, byte[]> listener = record ->
                subscriptionRegistry.dispatch(
                        record.topic(),
                        record.value(),
                        deserializer
                );

        container.setupMessageListener(listener);

        container.start();

        return container;
    }

    @PreDestroy
    public void stopContainers() {

        containers.values().forEach(
                ConcurrentMessageListenerContainer::stop
        );

        containers.clear();
    }
}
