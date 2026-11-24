package com.template.spring_service_template.infrastructureShared.middleware.autoconfigure;

import com.template.spring_service_template.infrastructureShared.middleware.filter.RequestContextFilter;
import com.template.spring_service_template.infrastructureShared.middleware.properties.MiddlewareProperties;
import com.template.spring_service_template.infrastructureShared.middleware.propagation.CorrelationIdResolver;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(MiddlewareProperties.class)
@ConditionalOnProperty(
        prefix = "platform.middleware",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class MiddlewareAutoConfiguration {

    @Bean
    @ConditionalOnProperty(
            prefix = "platform.middleware.request-id",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true
    )
    public FilterRegistrationBean<RequestContextFilter>
    requestContextFilterRegistration(
            MiddlewareProperties properties,
            CorrelationIdResolver correlationIdResolver
    ) {

        FilterRegistrationBean<RequestContextFilter> registration =
                new FilterRegistrationBean<>();

        registration.setFilter(
                new RequestContextFilter(properties, correlationIdResolver)
        );

        registration.setName("platformRequestContextFilter");
        registration.addUrlPatterns("/*");

        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);

        return registration;
    }
}