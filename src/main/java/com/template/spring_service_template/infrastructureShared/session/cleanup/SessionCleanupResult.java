package com.template.spring_service_template.infrastructureShared.session.cleanup;

public record SessionCleanupResult(
        int expiredSessions,
        long deletedSessions
) {
}