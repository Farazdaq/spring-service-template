
package com.template.spring_service_template.infrastructureShared.middleware.config;

import com.template.spring_service_template.infrastructureShared.middleware.propagation.CorrelationIdPropagationInterceptor;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(RestClient.class)
public class CorrelationIdRestClientConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "platformRestClient")
    public RestClient platformRestClient() {

        return RestClient.builder()
                .requestInterceptor(
                        new CorrelationIdPropagationInterceptor()
                )
                .build();
    }
}
