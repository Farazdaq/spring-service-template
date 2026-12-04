
package com.template.spring_service_template.infrastructureShared.security.handler;

import com.template.spring_service_template.infrastructureShared.security.handler.accessdenied.PlatformAccessDeniedHandler;
import com.template.spring_service_template.infrastructureShared.security.handler.entrypoint.PlatformAuthenticationEntryPoint;
import com.template.spring_service_template.infrastructureShared.security.handler.error.SecurityErrorResponseWriter;

import tools.jackson.databind.ObjectMapper;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class SecurityHandlerConfiguration {

    @Bean
    @ConditionalOnMissingBean(SecurityErrorResponseWriter.class)
    public SecurityErrorResponseWriter securityErrorResponseWriter(
            ObjectMapper objectMapper
    ) {
        return new SecurityErrorResponseWriter(objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean(PlatformAuthenticationEntryPoint.class)
    public PlatformAuthenticationEntryPoint platformAuthenticationEntryPoint(
            SecurityErrorResponseWriter responseWriter
    ) {
        return new PlatformAuthenticationEntryPoint(responseWriter);
    }

    @Bean
    @ConditionalOnMissingBean(PlatformAccessDeniedHandler.class)
    public PlatformAccessDeniedHandler platformAccessDeniedHandler(
            SecurityErrorResponseWriter responseWriter
    ) {
        return new PlatformAccessDeniedHandler(responseWriter);
    }
}
