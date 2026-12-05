package com.template.spring_service_template.infrastructureShared.session.cleanup;

import com.template.spring_service_template.infrastructureShared.session.config.SessionProperties;
import com.template.spring_service_template.infrastructureShared.session.contract.SessionStore;
import com.template.spring_service_template.infrastructureShared.session.model.Session;
import com.template.spring_service_template.infrastructureShared.session.model.SessionStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class SessionCleanupService {

    private static final int BATCH_SIZE = 500;

    private final SessionStore sessionStore;
    private final SessionProperties properties;
    private final Clock clock;

    public SessionCleanupService(
            SessionStore sessionStore,
            SessionProperties properties,
            Clock clock
    ) {
        this.sessionStore = sessionStore;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Processes one batch of expired sessions and deletes
     * historical records that have exceeded the retention period.
     */
    @Transactional
    public SessionCleanupResult cleanup() {

        if (!properties.isEnabled()
                || !properties.getCleanup().isEnabled()) {
            return new SessionCleanupResult(0, 0);
        }

        Instant now = clock.instant();

        /*
         * Find sessions that are still marked ACTIVE
         * but have passed their idle or absolute expiration.
         */
        List<Session> expiredSessions =
                sessionStore.findExpired(now, BATCH_SIZE);

        int expiredCount = 0;

        /*
         * Change their status to EXPIRED.
         *
         * The session remains in the database for the
         * configured historical retention period.
         */
        for (Session session : expiredSessions) {

            if (session.status() != SessionStatus.ACTIVE) {
                continue;
            }

            Session expiredSession = new Session(
                    session.sessionId(),
                    session.principal(),
                    SessionStatus.EXPIRED,
                    session.metadata(),
                    session.createdAt(),
                    session.lastActivityAt(),
                    session.expiresAt(),
                    session.absoluteExpiresAt(),
                    null
            );

            sessionStore.save(expiredSession);

            expiredCount++;
        }

        /*
         * Delete historical EXPIRED and REVOKED records
         * after their retention period has passed.
         */
        Duration retentionPeriod =
                properties.getCleanup().getRetentionPeriod();

        if (retentionPeriod == null || retentionPeriod.isNegative()) {
            throw new IllegalStateException(
                    "Session cleanup retention period cannot be negative."
            );
        }

        Instant retentionCutoff = now.minus(retentionPeriod);

        long deletedCount =
                sessionStore.deleteInactiveBefore(retentionCutoff);

        return new SessionCleanupResult(
                expiredCount,
                deletedCount
        );
    }
}