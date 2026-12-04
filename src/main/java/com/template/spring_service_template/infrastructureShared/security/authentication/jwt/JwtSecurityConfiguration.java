package com.template.spring_service_template.infrastructureShared.security.authentication.jwt;

import com.template.spring_service_template.infrastructureShared.security.config.SecurityProperties;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(
        prefix = "platform.security.jwt",
        name = "enabled",
        havingValue = "true"
)
public class JwtSecurityConfiguration {

    @Bean
    @ConditionalOnMissingBean(JwtDecoder.class)
    public JwtDecoder platformJwtDecoder(
            SecurityProperties properties
    ) {

        SecurityProperties.Jwt jwt = properties.getJwt();

        requireConfigured(
                jwt.getIssuerUri(),
                "issuer-uri"
        );

        requireConfigured(
                jwt.getJwkSetUri(),
                "jwk-set-uri"
        );

        requireConfigured(
                jwt.getAudience(),
                "audience"
        );

        if (jwt.getClockSkewSeconds() < 0) {

            throw new IllegalStateException(
                    "JWT clock skew cannot be negative."
            );
        }

        NimbusJwtDecoder decoder =
                NimbusJwtDecoder
                        .withJwkSetUri(jwt.getJwkSetUri())
                        .build();

        decoder.setJwtValidator(
                new JwtTokenValidator(
                        jwt.getIssuerUri(),
                        jwt.getAudience(),
                        jwt.getClockSkewSeconds()
                )
        );

        return decoder;
    }

    @Bean
    @ConditionalOnMissingBean
    public JwtAuthenticationConverter platformJwtAuthenticationConverter() {

        return new JwtAuthenticationConverter();
    }

    private void requireConfigured(
            String value,
            String propertyName
    ) {

        if (value == null || value.isBlank()) {

            throw new IllegalStateException(
                    "JWT property platform.security.jwt."
                            + propertyName
                            + " must be configured."
            );
        }
    }
}