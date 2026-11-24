package com.template.spring_service_template.infrastructureShared.cache.autoconfigure;

import com.template.spring_service_template.infrastructureShared.cache.config.CacheSettings;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@EnableCaching
@EnableConfigurationProperties(CacheProperties.class)
@ConditionalOnProperty(
        prefix = "platform.cache",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
@Import(CacheSettings.class)
public class CacheAutoConfiguration {

}