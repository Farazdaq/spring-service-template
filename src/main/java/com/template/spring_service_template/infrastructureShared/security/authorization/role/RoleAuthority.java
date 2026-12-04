package com.template.spring_service_template.infrastructureShared.security.authorization.role;

import java.util.Locale;
import java.util.Objects;

public final class RoleAuthority {

    private static final String PREFIX = "ROLE_";

    private RoleAuthority() {
    }

    public static String from(String role) {
        Objects.requireNonNull(role, "Role cannot be null.");

        String normalizedRole = role.trim()
                .toUpperCase(Locale.ROOT);

        if (normalizedRole.isBlank()) {
            throw new IllegalArgumentException(
                    "Role cannot be blank."
            );
        }

        return PREFIX + normalizedRole;
    }

    public static boolean isRoleAuthority(String authority) {
        return authority != null
                && authority.startsWith(PREFIX)
                && authority.length() > PREFIX.length();
    }
}