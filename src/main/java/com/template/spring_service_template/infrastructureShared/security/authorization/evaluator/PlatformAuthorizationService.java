package com.template.spring_service_template.infrastructureShared.security.authorization.evaluator;

import java.util.Collection;

public interface PlatformAuthorizationService {

    boolean isAuthenticated();

    boolean hasRole(String role);

    boolean hasPermission(String permission);

    boolean hasAnyRole(Collection<String> roles);

    boolean hasAnyPermission(Collection<String> permissions);

    boolean hasAllPermissions(Collection<String> permissions);
}