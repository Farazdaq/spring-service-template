package com.template.spring_service_template.infrastructureShared.session.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SessionProperties.class)
@EnableScheduling
public class SessionConfiguration {

    @Bean
    @ConditionalOnMissingBean(Clock.class)
    public Clock sessionClock() {
        return Clock.systemUTC();
    }
}