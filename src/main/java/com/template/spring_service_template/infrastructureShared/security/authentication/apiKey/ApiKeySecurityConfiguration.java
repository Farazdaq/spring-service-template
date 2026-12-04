package com.template.spring_service_template.infrastructureShared.security.authentication.apiKey;

import com.template.spring_service_template.infrastructureShared.security.config.SecurityProperties;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.boot.web.servlet.FilterRegistrationBean;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpStatus;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;

import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.beans.factory.annotation.Qualifier;
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(
        prefix = "platform.security.api-key",
        name = "enabled",
        havingValue = "true"
)
public class ApiKeySecurityConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ApiKeyValidator platformApiKeyValidator(
            ApiKeyCredentialStore credentialStore,
            SecurityProperties properties
    ) {

        return new ApiKeyValidator(
                credentialStore,
                properties.getApiKey().getPeppers()
        );
    }

    @Bean
    @ConditionalOnMissingBean
    public ApiKeyAuthenticationProvider platformApiKeyAuthenticationProvider(
            ApiKeyValidator validator
    ) {

        return new ApiKeyAuthenticationProvider(validator);
    }

    @Bean
    @ConditionalOnMissingBean(name = "apiKeyAuthenticationManager")
    public AuthenticationManager apiKeyAuthenticationManager(
            ApiKeyAuthenticationProvider provider
    ) {

        return new ProviderManager(provider);
    }

    @Bean
    @ConditionalOnMissingBean(name = "apiKeyAuthenticationEntryPoint")
    public AuthenticationEntryPoint apiKeyAuthenticationEntryPoint() {

        return new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED);
    }

    @Bean
    @ConditionalOnMissingBean
    public ApiKeyAuthenticationFilter platformApiKeyAuthenticationFilter(
            @Qualifier("apiKeyAuthenticationManager")
            AuthenticationManager apiKeyAuthenticationManager,

            @Qualifier("apiKeyAuthenticationEntryPoint")
            AuthenticationEntryPoint apiKeyAuthenticationEntryPoint,

            SecurityProperties properties
    ) {

        return new ApiKeyAuthenticationFilter(
                apiKeyAuthenticationManager,
                apiKeyAuthenticationEntryPoint,
                properties.getApiKey().getHeaderName()
        );
    }

    /**
     * Prevent Spring Boot from registering this filter as a
     * servlet-container filter outside Spring Security's chain.
     *
     * The filter is registered explicitly through HttpSecurity.
     */
    @Bean
    public FilterRegistrationBean<ApiKeyAuthenticationFilter>
    apiKeyFilterServletRegistration(
            ApiKeyAuthenticationFilter filter
    ) {

        FilterRegistrationBean<ApiKeyAuthenticationFilter> registration =
                new FilterRegistrationBean<>(filter);

        registration.setEnabled(false);

        return registration;
    }
}