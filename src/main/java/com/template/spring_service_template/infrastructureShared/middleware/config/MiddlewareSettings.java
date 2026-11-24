package com.template.spring_service_template.infrastructureShared.middleware.config;

import com.template.spring_service_template.infrastructureShared.middleware.interceptor.RequestTimingInterceptor;
import com.template.spring_service_template.infrastructureShared.middleware.properties.MiddlewareProperties;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(
        prefix = "platform.middleware.timing",
        name = "enabled",
        havingValue = "true"
)
public class MiddlewareSettings implements WebMvcConfigurer {

    private final RequestTimingInterceptor requestTimingInterceptor;

    public MiddlewareSettings(MiddlewareProperties properties) {
        this.requestTimingInterceptor =
                new RequestTimingInterceptor(properties);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(requestTimingInterceptor);
    }
}