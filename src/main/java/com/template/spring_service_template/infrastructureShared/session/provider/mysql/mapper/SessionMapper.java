
package com.template.spring_service_template.infrastructureShared.session.provider.mysql.mapper;

import com.template.spring_service_template.infrastructureShared.session.model.Session;
import com.template.spring_service_template.infrastructureShared.session.model.SessionMetadata;
import com.template.spring_service_template.infrastructureShared.session.model.SessionPrincipal;
import com.template.spring_service_template.infrastructureShared.session.provider.mysql.entity.SessionEntity;

import org.springframework.stereotype.Component;

/**
 * Converts between session domain models and MySQL entities.
 */
@Component
public class SessionMapper {

    /**
     * Converts a domain session into a JPA entity.
     */
    public SessionEntity toEntity(Session session) {

        SessionEntity entity = new SessionEntity();

        entity.setSessionId(session.sessionId());

        entity.setPrincipalId(
                session.principal().principalId()
        );

        entity.setPrincipalType(
                session.principal().principalType()
        );

        entity.setTenantId(
                session.principal().tenantId()
        );

        entity.setStatus(session.status());

        entity.setDeviceName(
                session.metadata().deviceName()
        );

        entity.setIpAddress(
                session.metadata().ipAddress()
        );

        entity.setUserAgent(
                session.metadata().userAgent()
        );

        entity.setCreatedAt(session.createdAt());

        entity.setLastActivityAt(session.lastActivityAt());

        entity.setExpiresAt(session.expiresAt());

        entity.setAbsoluteExpiresAt(
                session.absoluteExpiresAt()
        );

        entity.setRevokedAt(session.revokedAt());

        return entity;
    }

    /**
     * Converts a JPA entity into a domain session.
     */
    public Session toDomain(SessionEntity entity) {

        SessionPrincipal principal = new SessionPrincipal(
                entity.getPrincipalId(),
                entity.getPrincipalType(),
                entity.getTenantId()
        );

        SessionMetadata metadata = new SessionMetadata(
                entity.getDeviceName(),
                entity.getIpAddress(),
                entity.getUserAgent()
        );

        return new Session(
                entity.getSessionId(),
                principal,
                entity.getStatus(),
                metadata,
                entity.getCreatedAt(),
                entity.getLastActivityAt(),
                entity.getExpiresAt(),
                entity.getAbsoluteExpiresAt(),
                entity.getRevokedAt()
        );
    }
}
