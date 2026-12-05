
package com.template.spring_service_template.infrastructureShared.session.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Represents one authenticated session.
 *
 * This is a domain model independent of database
 * and persistence technology.
 *
 * A session has:
 * - An inactivity expiration deadline.
 * - An absolute expiration deadline.
 *
 * The session is usable only when its status is ACTIVE
 * and neither expiration deadline has been reached.
 */
public record Session(

        String sessionId,

        SessionPrincipal principal,

        SessionStatus status,

        SessionMetadata metadata,

        Instant createdAt,

        Instant lastActivityAt,

        Instant expiresAt,

        Instant absoluteExpiresAt,

        Instant revokedAt

) {

    public Session {

        Objects.requireNonNull(
                sessionId,
                "Session ID cannot be null"
        );

        Objects.requireNonNull(
                principal,
                "Session principal cannot be null"
        );

        Objects.requireNonNull(
                status,
                "Session status cannot be null"
        );

        Objects.requireNonNull(
                createdAt,
                "Creation time cannot be null"
        );

        Objects.requireNonNull(
                lastActivityAt,
                "Last activity time cannot be null"
        );

        Objects.requireNonNull(
                expiresAt,
                "Expiration time cannot be null"
        );

        Objects.requireNonNull(
                absoluteExpiresAt,
                "Absolute expiration time cannot be null"
        );

        sessionId = sessionId.trim();

        if (sessionId.isBlank()) {
            throw new IllegalArgumentException(
                    "Session ID cannot be blank"
            );
        }

        if (metadata == null) {
            metadata = SessionMetadata.unknown();
        }

        if (lastActivityAt.isBefore(createdAt)) {
            throw new IllegalArgumentException(
                    "Last activity cannot be before creation time"
            );
        }

        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException(
                    "Session expiration must be after creation time"
            );
        }

        if (absoluteExpiresAt.isBefore(expiresAt)) {
            throw new IllegalArgumentException(
                    "Absolute expiration cannot be before idle expiration"
            );
        }

        if (status == SessionStatus.REVOKED && revokedAt == null) {
            throw new IllegalArgumentException(
                    "Revoked sessions must have a revocation time"
            );
        }

        if (status != SessionStatus.REVOKED && revokedAt != null) {
            throw new IllegalArgumentException(
                    "Only revoked sessions can have a revocation time"
            );
        }
    }

    /**
     * Checks whether the session has passed either expiration deadline.
     */
    public boolean isExpiredAt(Instant now) {

        Objects.requireNonNull(now, "Current time cannot be null");

        return !now.isBefore(expiresAt)
                || !now.isBefore(absoluteExpiresAt);
    }

    /**
     * Checks whether the session can currently be used.
     */
    public boolean isUsableAt(Instant now) {

        return status == SessionStatus.ACTIVE
                && !isExpiredAt(now);
    }

    /**
     * Checks whether the session was explicitly revoked.
     */
    public boolean isRevoked() {
        return status == SessionStatus.REVOKED;
    }
}
