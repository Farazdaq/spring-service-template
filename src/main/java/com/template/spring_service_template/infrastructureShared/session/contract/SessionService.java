package com.template.spring_service_template.infrastructureShared.session.contract;

import com.template.spring_service_template.infrastructureShared.session.model.Session;
import com.template.spring_service_template.infrastructureShared.session.model.SessionMetadata;
import com.template.spring_service_template.infrastructureShared.session.model.SessionPrincipal;

import java.util.List;
import java.util.Optional;

public interface SessionService {

    Session create(
            SessionPrincipal principal,
            SessionMetadata metadata
    );

    Optional<Session> findById(String sessionId);

    Optional<Session> findUsable(String sessionId);

    List<Session> findAll(SessionPrincipal principal);

    /**
     * Records authenticated activity and renews idle expiration
     * when the activity update interval has elapsed.
     *
     * Returns empty when the session does not exist or is no
     * longer usable.
     */
    Optional<Session> recordActivity(String sessionId);

    void revoke(String sessionId);

    void revokeAll(SessionPrincipal principal);
}