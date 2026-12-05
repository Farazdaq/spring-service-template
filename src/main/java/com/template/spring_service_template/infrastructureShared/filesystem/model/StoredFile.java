
package com.template.spring_service_template.infrastructureShared.filesystem.model;

import java.time.Instant;

public record StoredFile(
        String storageKey,
        String originalFilename,
        String contentType,
        long size,
        String checksum,
        Instant storedAt
) {
}
