package com.template.spring_service_template.infrastructureShared.security.authorization.role;

import java.util.Objects;

public record Role(
        String code,
        String description
) {

    public Role {
        Objects.requireNonNull(code, "Role code cannot be null.");

        code = code.trim().toUpperCase(java.util.Locale.ROOT);

        if (code.isBlank()) {
            throw new IllegalArgumentException(
                    "Role code cannot be blank."
            );
        }

        if (!code.matches("[A-Z0-9_-]+")) {
            throw new IllegalArgumentException(
                    "Role code contains invalid characters."
            );
        }

        description = description == null
                ? ""
                : description.trim();
    }

    public String authority() {
        return RoleAuthority.from(code);
    }
}