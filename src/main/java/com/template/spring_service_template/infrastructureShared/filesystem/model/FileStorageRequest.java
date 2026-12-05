
package com.template.spring_service_template.infrastructureShared.filesystem.model;

import java.io.InputStream;
import java.util.Objects;

public record FileStorageRequest(
        InputStream inputStream,
        String originalFilename,
        String contentType,
        long size
) {

    public FileStorageRequest {
        Objects.requireNonNull(inputStream, "Input stream is required.");

        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException(
                    "Original filename is required."
            );
        }

        if (size < 0) {
            throw new IllegalArgumentException(
                    "File size cannot be negative."
            );
        }
    }
}
