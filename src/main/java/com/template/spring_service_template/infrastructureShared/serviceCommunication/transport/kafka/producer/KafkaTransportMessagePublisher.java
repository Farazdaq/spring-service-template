
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.producer;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageEnvelope;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageResult;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.MessageTransportType;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.model.PlatformMessage;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.contract.TransportMessagePublisher;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.config.KafkaTopicResolver;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.config.KafkaTransportProperties;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.serializer.KafkaMessageSerializer;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@ConditionalOnProperty(
        prefix = "platform.communication.kafka",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class KafkaTransportMessagePublisher
        implements TransportMessagePublisher {

    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final KafkaMessageSerializer serializer;
    private final KafkaTopicResolver topicResolver;
    private final KafkaTransportProperties properties;

    public KafkaTransportMessagePublisher(
            KafkaTemplate<String, byte[]> kafkaTemplate,
            KafkaMessageSerializer serializer,
            KafkaTopicResolver topicResolver,
            KafkaTransportProperties properties
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.serializer = serializer;
        this.topicResolver = topicResolver;
        this.properties = properties;
    }

    @Override
    public MessageTransportType transportType() {
        return MessageTransportType.KAFKA;
    }

    @Override
    public <T extends PlatformMessage> MessageResult publish(
            String destination,
            MessageEnvelope<T> message
    ) {

        Objects.requireNonNull(message, "Message envelope is required");

        String topic = topicResolver.resolve(destination);

        try {
            byte[] payload = serializer.serialize(message);

            String key = message.metadata()
                    .messageId()
                    .toString();

            SendResult<String, byte[]> result = kafkaTemplate
                    .send(topic, key, payload)
                    .get(
                            properties.getSendTimeout().toMillis(),
                            TimeUnit.MILLISECONDS
                    );

            return MessageResult.accepted(
                    message.metadata().messageId(),
                    topic,
                    MessageTransportType.KAFKA
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            return MessageResult.rejected(
                    message.metadata().messageId(),
                    topic,
                    MessageTransportType.KAFKA,
                    "Kafka publishing was interrupted"
            );

        } catch (ExecutionException | TimeoutException exception) {

            return MessageResult.rejected(
                    message.metadata().messageId(),
                    topic,
                    MessageTransportType.KAFKA,
                    "Kafka publishing failed: " + exception.getMessage()
            );

        } catch (RuntimeException exception) {

            return MessageResult.rejected(
                    message.metadata().messageId(),
                    topic,
                    MessageTransportType.KAFKA,
                    "Kafka publishing failed: " + exception.getMessage()
            );
        }
    }
}
