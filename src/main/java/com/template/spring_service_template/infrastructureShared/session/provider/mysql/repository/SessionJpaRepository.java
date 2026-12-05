
package com.template.spring_service_template.infrastructureShared.session.provider.mysql.repository;

import com.template.spring_service_template.infrastructureShared.session.model.SessionPrincipalType;
import com.template.spring_service_template.infrastructureShared.session.model.SessionStatus;
import com.template.spring_service_template.infrastructureShared.session.provider.mysql.entity.SessionEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SessionJpaRepository
        extends JpaRepository<SessionEntity, String> {

    /**
     * Finds all sessions belonging to a specific principal
     * and tenant.
     */
    List<SessionEntity> findAllByPrincipalIdAndPrincipalTypeAndTenantId(
            String principalId,
            SessionPrincipalType principalType,
            String tenantId
    );

    /**
     * Finds sessions whose idle and absolute expiration
     * deadlines have not passed.
     *
     * This method does not filter by ACTIVE status.
     * The application layer is responsible for checking status.
     */
    @Query("""
            SELECT s
            FROM SessionEntity s
            WHERE s.principalId = :principalId
              AND s.principalType = :principalType
              AND (
                    s.tenantId = :tenantId
                    OR (
                        s.tenantId IS NULL
                        AND :tenantId IS NULL
                    )
              )
              AND s.expiresAt > :now
              AND s.absoluteExpiresAt > :now
            """)
    List<SessionEntity> findUnexpiredByPrincipal(
            @Param("principalId") String principalId,
            @Param("principalType") SessionPrincipalType principalType,
            @Param("tenantId") String tenantId,
            @Param("now") Instant now
    );

    /**
     * Finds ACTIVE sessions whose idle or absolute expiration
     * deadline has passed.
     *
     * Pageable limits the number of records processed per batch.
     */
    @Query("""
            SELECT s
            FROM SessionEntity s
            WHERE s.status = :activeStatus
              AND (
                    s.expiresAt <= :now
                    OR s.absoluteExpiresAt <= :now
              )
            ORDER BY s.expiresAt ASC
            """)
    Page<SessionEntity> findExpired(
            @Param("now") Instant now,
            @Param("activeStatus") SessionStatus activeStatus,
            Pageable pageable
    );

    /**
     * Deletes expired and revoked records older than
     * the retention cutoff.
     *
     * ACTIVE records are never deleted by this operation.
     */
    @Modifying
    @Query("""
            DELETE FROM SessionEntity s
            WHERE (
                s.status = :expiredStatus
                AND s.expiresAt < :cutoff
            )
            OR (
                s.status = :revokedStatus
                AND s.revokedAt < :cutoff
            )
            """)
    int deleteInactiveBefore(
            @Param("cutoff") Instant cutoff,
            @Param("expiredStatus") SessionStatus expiredStatus,
            @Param("revokedStatus") SessionStatus revokedStatus
    );
}
