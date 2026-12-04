package com.template.spring_service_template.infrastructureShared.security.authentication.mtls;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(
        prefix = "platform.security.mtls",
        name = "enabled",
        havingValue = "true"
)
public class MtlsSecurityConfiguration {

    @Bean
    public Clock mtlsClock() {
        return Clock.systemUTC();
    }

    @Bean
    public MtlsAuthenticationManager mtlsAuthenticationManager(
            MtlsClientIdentityStore identityStore,
            Clock mtlsClock
    ) {
        return new MtlsAuthenticationManager(
                identityStore,
                mtlsClock
        );
    }

    @Bean
    public MtlsAuthenticationProvider mtlsAuthenticationProvider(
            MtlsAuthenticationManager mtlsAuthenticationManager
    ) {
        return new MtlsAuthenticationProvider(
                mtlsAuthenticationManager
        );
    }
}