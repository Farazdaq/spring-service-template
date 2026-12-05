package com.template.spring_service_template.infrastructureShared.session.cleanup;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "platform.session.cleanup",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class SessionCleanupScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(SessionCleanupScheduler.class);

    private final SessionCleanupService cleanupService;

    public SessionCleanupScheduler(
            SessionCleanupService cleanupService
    ) {
        this.cleanupService = cleanupService;
    }

    /**
     * Runs after the configured delay.
     *
     * The next execution is scheduled after the previous
     * execution finishes.
     */
    @Scheduled(fixedDelayString = "${platform.session.cleanup.interval:1h}")
    public void cleanupSessions() {

        try {

            SessionCleanupResult result =
                    cleanupService.cleanup();

            log.info(
                    "Session cleanup completed. Expired sessions: {}, deleted sessions: {}",
                    result.expiredSessions(),
                    result.deletedSessions()
            );

        } catch (Exception exception) {

            log.error(
                    "Session cleanup failed.",
                    exception
            );
        }
    }
}