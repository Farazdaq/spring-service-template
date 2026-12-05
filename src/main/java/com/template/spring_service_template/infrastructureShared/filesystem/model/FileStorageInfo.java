
package com.template.spring_service_template.infrastructureShared.filesystem.model;

public record FileStorageInfo(
        String provider,
        String storageKey,
        boolean available
) {
}
