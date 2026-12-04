
package com.template.spring_service_template.infrastructureShared.security.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration(proxyBeanMethods = false)
public class CorsConfiguration {

    @Bean
    @ConditionalOnProperty(
            prefix = "platform.security.cors",
            name = "enabled",
            havingValue = "true"
    )
    @ConditionalOnMissingBean(CorsConfigurationSource.class)
    public UrlBasedCorsConfigurationSource corsConfigurationSource(
            SecurityProperties properties
    ) {

        SecurityProperties.Cors corsProperties = properties.getCors();

        if (corsProperties.isAllowCredentials()
                && corsProperties.getAllowedOrigins().contains("*")) {

            throw new IllegalStateException(
                    "CORS cannot use wildcard origins when credentials are enabled."
            );
        }

        org.springframework.web.cors.CorsConfiguration cors =
                new org.springframework.web.cors.CorsConfiguration();

        cors.setAllowedOrigins(corsProperties.getAllowedOrigins());
        cors.setAllowedMethods(corsProperties.getAllowedMethods());
        cors.setAllowedHeaders(corsProperties.getAllowedHeaders());
        cors.setExposedHeaders(corsProperties.getExposedHeaders());
        cors.setAllowCredentials(corsProperties.isAllowCredentials());
        cors.setMaxAge(corsProperties.getMaxAge());

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", cors);

        return source;
    }
}
