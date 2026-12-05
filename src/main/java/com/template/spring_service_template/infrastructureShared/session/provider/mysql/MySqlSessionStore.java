
package com.template.spring_service_template.infrastructureShared.session.provider.mysql;

import com.template.spring_service_template.infrastructureShared.session.contract.SessionStore;
import com.template.spring_service_template.infrastructureShared.session.model.Session;
import com.template.spring_service_template.infrastructureShared.session.model.SessionPrincipal;
import com.template.spring_service_template.infrastructureShared.session.model.SessionStatus;
import com.template.spring_service_template.infrastructureShared.session.provider.mysql.entity.SessionEntity;
import com.template.spring_service_template.infrastructureShared.session.provider.mysql.mapper.SessionMapper;
import com.template.spring_service_template.infrastructureShared.session.provider.mysql.repository.SessionJpaRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * MySQL implementation of the SessionStore contract.
 */
@Repository
@Transactional(readOnly = true)
public class MySqlSessionStore implements SessionStore {

    private final SessionJpaRepository repository;

    private final SessionMapper mapper;

    public MySqlSessionStore(
            SessionJpaRepository repository,
            SessionMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    /**
     * Saves a new session or updates an existing session.
     */
    @Override
    @Transactional
    public Session save(Session session) {

        SessionEntity entity = mapper.toEntity(session);

        SessionEntity saved = repository.save(entity);

        return mapper.toDomain(saved);
    }

    /**
     * Finds a session using its unique identifier.
     */
    @Override
    public Optional<Session> findById(String sessionId) {

        return repository.findById(sessionId)
                .map(mapper::toDomain);
    }

    /**
     * Finds all sessions belonging to a principal.
     */
    @Override
    public List<Session> findAllByPrincipal(
            SessionPrincipal principal
    ) {

        return repository
                .findAllByPrincipalIdAndPrincipalTypeAndTenantId(
                        principal.principalId(),
                        principal.principalType(),
                        principal.tenantId()
                )
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    /**
     * Finds sessions whose expiration deadlines have not passed.
     */
    @Override
    public List<Session> findUnexpiredByPrincipal(
            SessionPrincipal principal,
            Instant now
    ) {

        return repository.findUnexpiredByPrincipal(
                        principal.principalId(),
                        principal.principalType(),
                        principal.tenantId(),
                        now
                )
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    /**
     * Retrieves a limited batch of ACTIVE sessions
     * that have passed an expiration deadline.
     */
    @Override
    public List<Session> findExpired(
            Instant now,
            int limit
    ) {

        if (limit < 1) {
            throw new IllegalArgumentException(
                    "Limit must be greater than zero"
            );
        }

        return repository.findExpired(
                        now,
                        SessionStatus.ACTIVE,
                        PageRequest.of(
                                0,
                                limit,
                                Sort.by(Sort.Direction.ASC, "expiresAt")
                        )
                )
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    /**
     * Deletes one session by its identifier.
     */
    @Override
    @Transactional
    public void deleteById(String sessionId) {

        repository.deleteById(sessionId);
    }

    /**
     * Deletes old expired and revoked sessions.
     */
    @Override
    @Transactional
    public long deleteInactiveBefore(Instant cutoff) {

        return repository.deleteInactiveBefore(
                cutoff,
                SessionStatus.EXPIRED,
                SessionStatus.REVOKED
        );
    }
}
