
package com.template.spring_service_template.infrastructureShared.security.authentication.mtls;

import java.util.Optional;

public interface MtlsClientIdentityStore {

    Optional<MtlsClientIdentity> findByCertificateFingerprint(
            String certificateFingerprint
    );
}
