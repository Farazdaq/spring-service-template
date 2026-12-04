
package com.template.spring_service_template.infrastructureShared.security.dataProtection.masking;

import com.template.spring_service_template.infrastructureShared.security.dataProtection.classification.DataClassification;

public interface DataMaskingService {

    String mask(String value, MaskingStrategy strategy);

    String mask(String value, DataClassification classification);
}
