package com.template.spring_service_template.infrastructureShared.security.authorization.permission;

import java.util.Objects;

public final class PermissionAuthority {

    private PermissionAuthority() {
    }

    public static String from(String permission) {

        Objects.requireNonNull(
                permission,
                "Permission cannot be null."
        );

        String normalizedPermission = permission.trim()
                .toLowerCase(java.util.Locale.ROOT);

        if (normalizedPermission.isBlank()) {
            throw new IllegalArgumentException(
                    "Permission cannot be blank."
            );
        }

        if (!normalizedPermission.matches(
                "[a-z0-9_-]+:[a-z0-9_-]+"
        )) {
            throw new IllegalArgumentException(
                    "Permission must follow the resource:action format."
            );
        }

        return normalizedPermission;
    }

    public static boolean isPermissionAuthority(String authority) {

        if (authority == null) {
            return false;
        }

        try {
            return from(authority).equals(authority);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}