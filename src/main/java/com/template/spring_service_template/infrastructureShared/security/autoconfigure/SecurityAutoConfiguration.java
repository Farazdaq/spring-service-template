package com.template.spring_service_template.infrastructureShared.security.autoconfigure;
import com.template.spring_service_template.infrastructureShared.security.authentication.jwt.JwtSecurityConfiguration;
import com.template.spring_service_template.infrastructureShared.security.config.*;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;

@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(HttpSecurity.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(SecurityProperties.class)
@Import({
        SecurityConfiguration.class,
        SecurityFilterChainConfiguration.class,
        SecurityHeadersConfiguration.class,
        CorsConfiguration.class,
        JwtSecurityConfiguration.class
})
public class SecurityAutoConfiguration {
}