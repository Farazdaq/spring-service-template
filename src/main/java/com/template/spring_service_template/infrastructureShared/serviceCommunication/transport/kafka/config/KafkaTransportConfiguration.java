
package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.kafka.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(KafkaTransportProperties.class)
public class KafkaTransportConfiguration {
}
