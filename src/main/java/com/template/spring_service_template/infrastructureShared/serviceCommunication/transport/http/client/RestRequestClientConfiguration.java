package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.http.client;

import com.template.spring_service_template.infrastructureShared.serviceCommunication.contract.RequestClient;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@Conditional(RestRequestClientCondition.class)
public class RestRequestClientConfiguration {

    @Bean
    @ConditionalOnMissingBean(RequestClient.class)
    public RequestClient restRequestClient(
            RestClient.Builder builder,
            ServiceEndpointResolver endpointResolver
    ) {
        return new RestRequestClient(
                builder.build(),
                endpointResolver
        );
    }
}