package com.template.spring_service_template.infrastructureShared.session.application;

import com.template.spring_service_template.infrastructureShared.session.config.SessionProperties;
import com.template.spring_service_template.infrastructureShared.session.contract.SessionService;
import com.template.spring_service_template.infrastructureShared.session.contract.SessionStore;
import com.template.spring_service_template.infrastructureShared.session.exception.SessionLimitExceededException;
import com.template.spring_service_template.infrastructureShared.session.exception.SessionManagementDisabledException;
import com.template.spring_service_template.infrastructureShared.session.exception.SessionNotFoundException;
import com.template.spring_service_template.infrastructureShared.session.model.Session;
import com.template.spring_service_template.infrastructureShared.session.model.SessionMetadata;
import com.template.spring_service_template.infrastructureShared.session.model.SessionPrincipal;
import com.template.spring_service_template.infrastructureShared.session.model.SessionStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class DefaultSessionService implements SessionService {

    private static final String SESSION_ID_PREFIX = "ses_";

    private static final int SESSION_ID_RANDOM_BYTES = 32;

    private final SessionStore sessionStore;

    private final SessionProperties properties;

    private final Clock clock;

    private final SecureRandom secureRandom;

    public DefaultSessionService(
            SessionStore sessionStore,
            SessionProperties properties,
            Clock clock
    ) {
        this.sessionStore = sessionStore;
        this.properties = properties;
        this.clock = clock;
        this.secureRandom = new SecureRandom();
    }

    /**
     * Creates a new authenticated session.
     */
    @Override
    @Transactional
    public Session create(
            SessionPrincipal principal,
            SessionMetadata metadata
    ) {

        ensureEnabled();

        Objects.requireNonNull(principal, "Session principal cannot be null");

        if (metadata == null) {
            metadata = SessionMetadata.unknown();
        }

        validateConfiguration();

        Instant now = clock.instant();

        /*
         * Check how many currently usable sessions
         * already belong to this principal.
         */
        List<Session> existingSessions =
                sessionStore.findUnexpiredByPrincipal(principal, now);

        long activeSessionCount = existingSessions.stream()
                .filter(session -> session.isUsableAt(now))
                .count();

        int maximumSessions =
                properties.getMaximumSessionsPerPrincipal();

        if (activeSessionCount >= maximumSessions) {
            throw new SessionLimitExceededException(
                    "Maximum number of active sessions reached. Maximum allowed: "
                            + maximumSessions
            );
        }

        /*
         * Calculate absolute expiration.
         *
         * Example:
         * Login time: 10:00
         * Maximum lifetime: 7 days
         * Absolute expiration: 7 days after login.
         */
        Instant absoluteExpiresAt =
                now.plus(properties.getMaximumLifetime());

        /*
         * Calculate idle expiration.
         *
         * The idle expiration must never exceed
         * the absolute expiration.
         */
        Instant idleExpiresAt =
                now.plus(properties.getIdleTimeout());

        Instant expiresAt = idleExpiresAt.isBefore(absoluteExpiresAt)
                ? idleExpiresAt
                : absoluteExpiresAt;

        /*
         * Create the session domain model.
         */
        Session session = new Session(
                generateSessionId(),
                principal,
                SessionStatus.ACTIVE,
                metadata,
                now,
                now,
                expiresAt,
                absoluteExpiresAt,
                null
        );

        /*
         * Persist the session through the contract.
         */
        return sessionStore.save(session);
    }

    /**
     * Finds a session regardless of its current status.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<Session> findById(String sessionId) {

        if (sessionId == null || sessionId.isBlank()) {
            return Optional.empty();
        }

        return sessionStore.findById(sessionId);
    }

    /**
     * Finds a session only if it is currently usable.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<Session> findUsable(String sessionId) {

        if (sessionId == null || sessionId.isBlank()) {
            return Optional.empty();
        }

        Instant now = clock.instant();

        return sessionStore.findById(sessionId)
                .filter(session -> session.isUsableAt(now));
    }

    /**
     * Returns all sessions belonging to a principal.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Session> findAll(SessionPrincipal principal) {

        Objects.requireNonNull(principal, "Session principal cannot be null");

        return sessionStore.findAllByPrincipal(principal);
    }

    /**
     * Revokes one session.
     */
    @Override
    @Transactional
    public void revoke(String sessionId) {

        ensureEnabled();

        Session session = sessionStore.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        if (session.status() == SessionStatus.REVOKED) {
            return;
        }

        Instant now = clock.instant();

        Session revokedSession = new Session(
                session.sessionId(),
                session.principal(),
                SessionStatus.REVOKED,
                session.metadata(),
                session.createdAt(),
                session.lastActivityAt(),
                session.expiresAt(),
                session.absoluteExpiresAt(),
                now
        );

        sessionStore.save(revokedSession);
    }

    /**
     * Revokes every session belonging to a principal.
     */
    @Override
    @Transactional
    public void revokeAll(SessionPrincipal principal) {

        ensureEnabled();

        Objects.requireNonNull(principal, "Session principal cannot be null");

        Instant now = clock.instant();

        List<Session> sessions =
                sessionStore.findAllByPrincipal(principal);

        for (Session session : sessions) {

            if (session.status() == SessionStatus.REVOKED) {
                continue;
            }

            Session revokedSession = new Session(
                    session.sessionId(),
                    session.principal(),
                    SessionStatus.REVOKED,
                    session.metadata(),
                    session.createdAt(),
                    session.lastActivityAt(),
                    session.expiresAt(),
                    session.absoluteExpiresAt(),
                    now
            );

            sessionStore.save(revokedSession);
        }
    }

    /**
     * Generates a cryptographically random session identifier.
     */
    private String generateSessionId() {

        byte[] randomBytes = new byte[SESSION_ID_RANDOM_BYTES];

        secureRandom.nextBytes(randomBytes);

        String encoded = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        return SESSION_ID_PREFIX + encoded;
    }

    /**
     * Ensures that session infrastructure is enabled.
     */
    private void ensureEnabled() {

        if (!properties.isEnabled()) {
            throw new SessionManagementDisabledException();
        }
    }

    /**
     * Validates the configuration before creating sessions.
     */
    private void validateConfiguration() {

        Duration idleTimeout = properties.getIdleTimeout();

        Duration maximumLifetime = properties.getMaximumLifetime();

        int maximumSessions = properties.getMaximumSessionsPerPrincipal();

        if (idleTimeout == null
                || idleTimeout.isZero()
                || idleTimeout.isNegative()) {

            throw new IllegalStateException(
                    "Session idle timeout must be greater than zero."
            );
        }

        if (maximumLifetime == null
                || maximumLifetime.isZero()
                || maximumLifetime.isNegative()) {

            throw new IllegalStateException(
                    "Session maximum lifetime must be greater than zero."
            );
        }

        if (maximumSessions <= 0) {
            throw new IllegalStateException(
                    "Maximum sessions per principal must be greater than zero."
            );
        }


        Duration activityUpdateInterval =
                properties.getActivityUpdateInterval();

        if (activityUpdateInterval == null
                || activityUpdateInterval.isZero()
                || activityUpdateInterval.isNegative()) {

            throw new IllegalStateException(
                    "Session activity update interval must be greater than zero."
            );
        }
    }


    /**
     * Records authenticated activity for an existing session.
     *
     * Activity is persisted only when the configured update
     * interval has elapsed.
     *
     * The idle expiration is renewed without exceeding
     * the absolute expiration.
     */
    @Override
    @Transactional
    public Optional<Session> recordActivity(String sessionId) {

        ensureEnabled();

        if (sessionId == null || sessionId.isBlank()) {
            return Optional.empty();
        }

        Instant now = clock.instant();

        /*
         * Find the existing session.
         */
        Optional<Session> existingSession =
                sessionStore.findById(sessionId);

        if (existingSession.isEmpty()) {
            return Optional.empty();
        }

        Session session = existingSession.get();

        /*
         * Never renew a revoked or expired session.
         */
        if (!session.isUsableAt(now)) {
            return Optional.empty();
        }

        /*
         * Determine whether enough time has passed
         * since the previous activity update.
         */
        Duration updateInterval =
                properties.getActivityUpdateInterval();

        if (updateInterval == null
                || updateInterval.isZero()
                || updateInterval.isNegative()) {

            throw new IllegalStateException(
                    "Session activity update interval must be greater than zero."
            );
        }

        Instant nextActivityUpdate =
                session.lastActivityAt().plus(updateInterval);

        /*
         * Avoid unnecessary database writes.
         *
         * The existing session remains valid.
         */
        if (now.isBefore(nextActivityUpdate)) {
            return Optional.of(session);
        }

        /*
         * Calculate the new idle expiration.
         */
        Instant requestedExpiry =
                now.plus(properties.getIdleTimeout());

        /*
         * Never extend beyond absolute expiration.
         */
        Instant newExpiresAt =
                requestedExpiry.isBefore(session.absoluteExpiresAt())
                        ? requestedExpiry
                        : session.absoluteExpiresAt();

        /*
         * Create an updated immutable session.
         */
        Session updatedSession = new Session(
                session.sessionId(),
                session.principal(),
                SessionStatus.ACTIVE,
                session.metadata(),
                session.createdAt(),
                now,
                newExpiresAt,
                session.absoluteExpiresAt(),
                null
        );

        /*
         * Persist the updated session.
         */
        Session savedSession = sessionStore.save(updatedSession);

        return Optional.of(savedSession);
    }
}