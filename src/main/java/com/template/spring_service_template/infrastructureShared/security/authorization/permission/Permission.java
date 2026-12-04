package com.template.spring_service_template.infrastructureShared.security.authorization.permission;

import java.util.Objects;

public record Permission(
        String code,
        String description
) {

    public Permission {
        Objects.requireNonNull(
                code,
                "Permission code cannot be null."
        );

        code = PermissionAuthority.from(code);

        description = description == null
                ? ""
                : description.trim();
    }

    public String authority() {
        return PermissionAuthority.from(code);
    }
}