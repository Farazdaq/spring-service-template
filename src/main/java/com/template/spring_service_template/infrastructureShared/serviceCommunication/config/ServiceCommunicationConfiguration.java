
package com.template.spring_service_template.infrastructureShared.serviceCommunication.config;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.application.DefaultLocalEventPublisher;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.application.DefaultMessageDispatcher;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.application.DefaultMessagePublisher;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessageConsumer;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.MessagePublisher;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.event.EventRegistry;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.event.IntegrationEventHandler;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.event.IntegrationEventPublisher;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.event.LocalEventHandler;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.event.LocalEventPublisher;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.contract.TransportMessageConsumer;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.contract.TransportMessagePublisher;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.registry.MessageTransportRegistry;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.routing.DefaultTransportMessageConsumer;
import com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.routing.DefaultTransportMessagePublisher;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ServiceCommunicationProperties.class)
public class ServiceCommunicationConfiguration {

    /**
     * Registry of supported integration event types and schema versions.
     */
    @Bean
    public EventRegistry eventRegistry() {
        return new EventRegistry();
    }

    /**
     * Registers the in-process domain event publisher.
     */
    @Bean
    public LocalEventPublisher localEventPublisher(
            List<LocalEventHandler<?>> handlers
    ) {
        return new DefaultLocalEventPublisher(handlers);
    }

    /**
     * Discovers and registers available transport adapters.
     */
    @Bean
    public MessageTransportRegistry messageTransportRegistry(
            List<TransportMessagePublisher> publishers,
            List<TransportMessageConsumer> consumers
    ) {
        return new MessageTransportRegistry(
                publishers,
                consumers
        );
    }

    /**
     * Creates the generic message publisher when a transport publisher
     * implementation is available.
     */
    @Bean
    @ConditionalOnBean(TransportMessagePublisher.class)
    @ConditionalOnProperty(
            prefix = "platform.communication",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true
    )
    public MessagePublisher messagePublisher(
            MessageTransportRegistry registry,
            ServiceCommunicationProperties properties
    ) {
        return new DefaultTransportMessagePublisher(
                registry,
                properties
        );
    }

    /**
     * Creates the generic message consumer when a transport consumer
     * implementation is available.
     */
    @Bean
    @ConditionalOnBean(TransportMessageConsumer.class)
    @ConditionalOnProperty(
            prefix = "platform.communication",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true
    )
    public MessageConsumer messageConsumer(
            MessageTransportRegistry registry,
            ServiceCommunicationProperties properties
    ) {
        return new DefaultTransportMessageConsumer(
                registry,
                properties
        );
    }

    /**
     * Creates the application-facing integration event publisher.
     */
    @Bean
    @ConditionalOnBean(MessagePublisher.class)
    @ConditionalOnProperty(
            prefix = "platform.communication",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true
    )
    public IntegrationEventPublisher integrationEventPublisher(
            MessagePublisher messagePublisher,
            ServiceCommunicationProperties properties
    ) {
        return new DefaultMessagePublisher(
                messagePublisher,
                properties
        );
    }

    /**
     * Registers integration event handlers with the configured
     * transport consumer.
     */
    @Bean
    @ConditionalOnBean(MessageConsumer.class)
    @ConditionalOnProperty(
            prefix = "platform.communication",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true
    )
    public DefaultMessageDispatcher messageDispatcher(
            MessageConsumer messageConsumer,
            EventRegistry eventRegistry,
            List<IntegrationEventHandler<?>> handlers,
            ServiceCommunicationProperties properties
    ) {
        return new DefaultMessageDispatcher(
                messageConsumer,
                eventRegistry,
                handlers,
                properties
        );
    }
}
