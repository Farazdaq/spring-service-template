
package com.template.spring_service_template.infrastructureShared.session.provider.mysql.entity;

import com.template.spring_service_template.infrastructureShared.session.model.SessionPrincipalType;
import com.template.spring_service_template.infrastructureShared.session.model.SessionStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * JPA entity representing a persisted authenticated session.
 *
 * This class belongs exclusively to the MySQL provider.
 */
@Entity
@Table(
        name = "platform_sessions",
        indexes = {
                @Index(
                        name = "idx_session_principal",
                        columnList = "principal_id, principal_type, tenant_id"
                ),
                @Index(
                        name = "idx_session_status_expiry",
                        columnList = "status, expires_at"
                ),
                @Index(
                        name = "idx_session_absolute_expiry",
                        columnList = "absolute_expires_at"
                )
        }
)
public class SessionEntity {

    @Id
    @Column(
            name = "session_id",
            nullable = false,
            length = 64
    )
    private String sessionId;

    @Column(
            name = "principal_id",
            nullable = false,
            length = 128
    )
    private String principalId;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "principal_type",
            nullable = false,
            length = 32
    )
    private SessionPrincipalType principalType;

    @Column(
            name = "tenant_id",
            length = 128
    )
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 20
    )
    private SessionStatus status;

    @Column(
            name = "device_name",
            length = 255
    )
    private String deviceName;

    @Column(
            name = "ip_address",
            length = 45
    )
    private String ipAddress;

    @Column(
            name = "user_agent",
            length = 1000
    )
    private String userAgent;

    @Column(
            name = "created_at",
            nullable = false
    )
    private Instant createdAt;

    @Column(
            name = "last_activity_at",
            nullable = false
    )
    private Instant lastActivityAt;

    @Column(
            name = "expires_at",
            nullable = false
    )
    private Instant expiresAt;

    @Column(
            name = "absolute_expires_at",
            nullable = false
    )
    private Instant absoluteExpiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    public SessionEntity() {
        // Required by JPA.
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getPrincipalId() {
        return principalId;
    }

    public void setPrincipalId(String principalId) {
        this.principalId = principalId;
    }

    public SessionPrincipalType getPrincipalType() {
        return principalType;
    }

    public void setPrincipalType(SessionPrincipalType principalType) {
        this.principalType = principalType;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public void setStatus(SessionStatus status) {
        this.status = status;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getLastActivityAt() {
        return lastActivityAt;
    }

    public void setLastActivityAt(Instant lastActivityAt) {
        this.lastActivityAt = lastActivityAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getAbsoluteExpiresAt() {
        return absoluteExpiresAt;
    }

    public void setAbsoluteExpiresAt(Instant absoluteExpiresAt) {
        this.absoluteExpiresAt = absoluteExpiresAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public void setRevokedAt(Instant revokedAt) {
        this.revokedAt = revokedAt;
    }
}
