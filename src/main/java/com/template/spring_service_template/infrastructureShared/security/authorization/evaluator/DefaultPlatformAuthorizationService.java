package com.template.spring_service_template.infrastructureShared.security.authorization.evaluator;

import com.template.spring_service_template.infrastructureShared.security.authorization.permission.PermissionAuthority;
import com.template.spring_service_template.infrastructureShared.security.authorization.role.RoleAuthority;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

public class DefaultPlatformAuthorizationService
        implements PlatformAuthorizationService {

    @Override
    public boolean isAuthenticated() {

        Authentication authentication = getAuthentication();

        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    @Override
    public boolean hasRole(String role) {

        if (!isAuthenticated()) {
            return false;
        }

        String requiredAuthority = RoleAuthority.from(role);

        return getAuthorities().contains(requiredAuthority);
    }

    @Override
    public boolean hasPermission(String permission) {

        if (!isAuthenticated()) {
            return false;
        }

        String requiredAuthority =
                PermissionAuthority.from(permission);

        return getAuthorities().contains(requiredAuthority);
    }

    @Override
    public boolean hasAnyRole(Collection<String> roles) {

        if (!isAuthenticated() || roles == null || roles.isEmpty()) {
            return false;
        }

        Set<String> authorities = getAuthorities();

        return roles.stream()
                .map(RoleAuthority::from)
                .anyMatch(authorities::contains);
    }

    @Override
    public boolean hasAnyPermission(Collection<String> permissions) {

        if (!isAuthenticated()
                || permissions == null
                || permissions.isEmpty()) {
            return false;
        }

        Set<String> authorities = getAuthorities();

        return permissions.stream()
                .map(PermissionAuthority::from)
                .anyMatch(authorities::contains);
    }

    @Override
    public boolean hasAllPermissions(Collection<String> permissions) {

        if (!isAuthenticated()
                || permissions == null
                || permissions.isEmpty()) {
            return false;
        }

        Set<String> authorities = getAuthorities();

        return permissions.stream()
                .map(PermissionAuthority::from)
                .allMatch(authorities::contains);
    }

    private Authentication getAuthentication() {

        return SecurityContextHolder
                .getContext()
                .getAuthentication();
    }

    private Set<String> getAuthorities() {

        Authentication authentication = getAuthentication();

        if (authentication == null) {
            return Set.of();
        }

        return authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toUnmodifiableSet());
    }
}