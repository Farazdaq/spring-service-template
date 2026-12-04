package com.template.spring_service_template.infrastructureShared.security.authentication.apiKey;

import java.util.Optional;

public interface ApiKeyCredentialStore {

    Optional<ApiKeyCredential> findByKeyId(String keyId);
}