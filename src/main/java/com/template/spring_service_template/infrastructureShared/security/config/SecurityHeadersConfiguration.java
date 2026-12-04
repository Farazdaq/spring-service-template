
package com.template.spring_service_template.infrastructureShared.security.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration(proxyBeanMethods = false)
public class SecurityHeadersConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "securityHeadersCustomizer")
    public Customizer<HeadersConfigurer<HttpSecurity>> securityHeadersCustomizer(
            SecurityProperties properties
    ) {

        return headers -> {

            // Prevent browsers from interpreting responses as a different MIME type.
            headers.contentTypeOptions(Customizer.withDefaults());

            // Prevent this application from being embedded in frames.
            headers.frameOptions(frame -> frame.deny());

            // Control how much referrer information the browser sends.
            headers.referrerPolicy(referrer ->
                    referrer.policy(
                            ReferrerPolicyHeaderWriter.ReferrerPolicy
                                    .STRICT_ORIGIN_WHEN_CROSS_ORIGIN
                    )
            );

            // Tell browsers to use HTTPS for future requests.
            if (properties.getHeaders().isHstsEnabled()) {

                headers.httpStrictTransportSecurity(hsts ->
                        hsts
                                .maxAgeInSeconds(
                                        properties.getHeaders().getHstsMaxAge()
                                )
                                .includeSubDomains(
                                        properties.getHeaders()
                                                .isHstsIncludeSubDomains()
                                )
                );
            }
        };
    }
}
