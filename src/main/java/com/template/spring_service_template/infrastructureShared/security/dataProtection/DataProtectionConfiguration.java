
package com.template.spring_service_template.infrastructureShared.security.dataProtection;

import com.template.spring_service_template.infrastructureShared.security.cryptography.encryption.EncryptionService;
import com.template.spring_service_template.infrastructureShared.security.dataProtection.encryption.DefaultSensitiveDataProtectionService;
import com.template.spring_service_template.infrastructureShared.security.dataProtection.encryption.SensitiveDataProtectionService;
import com.template.spring_service_template.infrastructureShared.security.dataProtection.masking.DataMaskingService;
import com.template.spring_service_template.infrastructureShared.security.dataProtection.masking.DefaultDataMaskingService;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class DataProtectionConfiguration {

    @Bean
    @ConditionalOnMissingBean(DataMaskingService.class)
    public DataMaskingService dataMaskingService() {
        return new DefaultDataMaskingService();
    }

    @Bean
    @ConditionalOnBean(EncryptionService.class)
    @ConditionalOnMissingBean(SensitiveDataProtectionService.class)
    public SensitiveDataProtectionService sensitiveDataProtectionService(
            EncryptionService encryptionService
    ) {
        return new DefaultSensitiveDataProtectionService(
                encryptionService
        );
    }
}
