
package com.template.spring_service_template.infrastructureShared.session.contract;

import com.template.spring_service_template.infrastructureShared.session.model.Session;
import com.template.spring_service_template.infrastructureShared.session.model.SessionPrincipal;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for session storage.
 *
 * Implementations may use MySQL, PostgreSQL, or another
 * persistence technology.
 *
 * The application layer must not depend on a specific provider.
 */
public interface SessionStore {

    /**
     * Persists a new session or updates an existing session.
     *
     * @param session session to persist
     * @return persisted session
     */
    Session save(Session session);

    /**
     * Finds a session by its unique identifier.
     *
     * @param sessionId session identifier
     * @return matching session, if present
     */
    Optional<Session> findById(String sessionId);

    /**
     * Finds all sessions belonging to a principal.
     *
     * @param principal session owner
     * @return sessions belonging to that principal
     */
    List<Session> findAllByPrincipal(SessionPrincipal principal);

    /**
     * Finds sessions that have not passed their expiration
     * deadlines according to the supplied instant.
     *
     * @param principal session owner
     * @param now current time
     * @return currently unexpired sessions
     */
    List<Session> findUnexpiredByPrincipal(
            SessionPrincipal principal,
            Instant now
    );

    /**
     * Finds expired sessions that can be processed by cleanup.
     *
     * @param now current time
     * @param limit maximum number of records to return
     * @return expired sessions
     */
    List<Session> findExpired(
            Instant now,
            int limit
    );

    /**
     * Deletes a session by its identifier.
     *
     * @param sessionId session identifier
     */
    void deleteById(String sessionId);

    /**
     * Deletes sessions that were explicitly revoked or expired
     * before the supplied retention cutoff.
     *
     * @param cutoff sessions older than this instant are eligible
     * @return number of deleted sessions
     */
    long deleteInactiveBefore(Instant cutoff);
}
