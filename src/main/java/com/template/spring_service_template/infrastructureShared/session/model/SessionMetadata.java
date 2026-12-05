
package com.template.spring_service_template.infrastructureShared.session.model;

/**
 * Contains non-authentication metadata about the device
 * and environment associated with a session.
 *
 * These values are informational and must never be
 * treated as authentication credentials.
 */
public record SessionMetadata(

        String deviceName,

        String ipAddress,

        String userAgent

) {

    public SessionMetadata {

        deviceName = normalize(deviceName);
        ipAddress = normalize(ipAddress);
        userAgent = normalize(userAgent);

        validateLength(deviceName, 255, "Device name");
        validateLength(ipAddress, 45, "IP address");
        validateLength(userAgent, 1000, "User agent");
    }

    /**
     * Returns metadata when device information is unavailable.
     */
    public static SessionMetadata unknown() {
        return new SessionMetadata(null, null, null);
    }

    private static String normalize(String value) {

        if (value == null) {
            return null;
        }

        String normalized = value.trim();

        return normalized.isEmpty() ? null : normalized;
    }

    private static void validateLength(
            String value,
            int maximumLength,
            String fieldName
    ) {

        if (value != null && value.length() > maximumLength) {
            throw new IllegalArgumentException(
                    fieldName + " cannot exceed "
                            + maximumLength + " characters"
            );
        }
    }
}
