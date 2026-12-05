
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.error;

import org.apache.kafka.common.TopicPartition;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(KafkaErrorProperties.class)
@ConditionalOnProperty(
        prefix = "platform.communication.kafka.error",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class KafkaErrorHandlerConfiguration {

    @Bean
    public DefaultErrorHandler kafkaDefaultErrorHandler(
            KafkaTemplate<String, byte[]> kafkaTemplate,
            KafkaErrorProperties properties,
            KafkaDeadLetterTopicResolver topicResolver
    ) {

        if (properties.getMaxAttempts() < 1) {
            throw new IllegalArgumentException(
                    "Kafka max attempts must be at least 1"
            );
        }

        if (properties.getInitialInterval() == null
                || properties.getInitialInterval().isNegative()
                || properties.getInitialInterval().isZero()) {
            throw new IllegalArgumentException(
                    "Kafka initial retry interval must be positive"
            );
        }

        if (properties.getMaxInterval() == null
                || properties.getMaxInterval().compareTo(
                properties.getInitialInterval()
        ) < 0) {
            throw new IllegalArgumentException(
                    "Kafka maximum retry interval must be at least "
                            + "the initial interval"
            );
        }

        if (properties.getMultiplier() < 1.0) {
            throw new IllegalArgumentException(
                    "Kafka retry multiplier must be at least 1.0"
            );
        }

        ExponentialBackOffWithMaxRetries backOff =
                new ExponentialBackOffWithMaxRetries(
                        properties.getMaxAttempts() - 1
                );

        backOff.setInitialInterval(
                properties.getInitialInterval().toMillis()
        );

        backOff.setMultiplier(properties.getMultiplier());

        backOff.setMaxInterval(
                properties.getMaxInterval().toMillis()
        );

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) -> new TopicPartition(
                                topicResolver.resolve(record.topic()),
                                record.partition()
                        )
                );

        return new DefaultErrorHandler(recoverer, backOff);
    }
}
