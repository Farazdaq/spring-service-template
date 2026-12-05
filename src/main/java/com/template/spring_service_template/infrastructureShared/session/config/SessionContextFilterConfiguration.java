package com.template.spring_service_template.infrastructureShared.session.config;

import com.template.spring_service_template.infrastructureShared.session.resolver.SessionContextFilter;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class SessionContextFilterConfiguration {

    @Bean
    public FilterRegistrationBean<SessionContextFilter> sessionContextFilterRegistration(
            SessionContextFilter filter
    ) {

        FilterRegistrationBean<SessionContextFilter> registration =
                new FilterRegistrationBean<>();

        registration.setFilter(filter);
        registration.setEnabled(false);

        return registration;
    }
}