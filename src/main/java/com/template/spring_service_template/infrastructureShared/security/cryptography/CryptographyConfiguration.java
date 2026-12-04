package com.template.spring_service_template.infrastructureShared.security.cryptography;

import com.template.spring_service_template.infrastructureShared.security.cryptography.config.CryptographyProperties;
import com.template.spring_service_template.infrastructureShared.security.cryptography.encryption.AesGcmEncryptionService;
import com.template.spring_service_template.infrastructureShared.security.cryptography.encryption.EncryptionService;
import com.template.spring_service_template.infrastructureShared.security.cryptography.hashing.DigestService;
import com.template.spring_service_template.infrastructureShared.security.cryptography.hashing.HmacService;
import com.template.spring_service_template.infrastructureShared.security.cryptography.hashing.HmacSha256Service;
import com.template.spring_service_template.infrastructureShared.security.cryptography.hashing.Sha256DigestService;
import com.template.spring_service_template.infrastructureShared.security.cryptography.keys.ConfiguredEncryptionKeyProvider;
import com.template.spring_service_template.infrastructureShared.security.cryptography.keys.EncryptionKeyProvider;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CryptographyProperties.class)
public class CryptographyConfiguration {

    @Bean
    @ConditionalOnMissingBean(DigestService.class)
    public DigestService digestService() {
        return new Sha256DigestService();
    }

    @Bean
    @ConditionalOnMissingBean(HmacService.class)
    public HmacService hmacService() {
        return new HmacSha256Service();
    }

    @Bean
    @ConditionalOnProperty(
            prefix = "platform.security.cryptography",
            name = "enabled",
            havingValue = "true"
    )
    @ConditionalOnMissingBean(EncryptionKeyProvider.class)
    public EncryptionKeyProvider encryptionKeyProvider(
            CryptographyProperties properties
    ) {
        return new ConfiguredEncryptionKeyProvider(properties);
    }

    @Bean
    @ConditionalOnProperty(
            prefix = "platform.security.cryptography",
            name = "enabled",
            havingValue = "true"
    )
    @ConditionalOnMissingBean(EncryptionService.class)
    public EncryptionService encryptionService(
            EncryptionKeyProvider keyProvider
    ) {
        return new AesGcmEncryptionService(keyProvider);
    }
}