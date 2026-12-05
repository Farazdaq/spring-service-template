package com.template.spring_service_template.infrastructureShared.session.context;

import com.template.spring_service_template.infrastructureShared.session.model.Session;
import com.template.spring_service_template.infrastructureShared.session.model.SessionPrincipal;

import java.util.Objects;

public record SessionContext(Session session) {

    public SessionContext {
        Objects.requireNonNull(session, "Session cannot be null");
    }

    public String sessionId() {
        return session.sessionId();
    }

    public SessionPrincipal principal() {
        return session.principal();
    }

    public String principalId() {
        return session.principal().principalId();
    }

    public String tenantId() {
        return session.principal().tenantId();
    }
}