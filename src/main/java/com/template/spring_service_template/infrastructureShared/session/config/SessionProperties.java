
package com.template.spring_service_template.infrastructureShared.session.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Central configuration for the shared session infrastructure.
 *
 * All application modules use the same session policies.
 */
@ConfigurationProperties(prefix = "platform.session")
public class SessionProperties {

    /**
     * Enables or disables the session infrastructure.
     */
    private boolean enabled = true;

    /**
     * Default inactivity timeout.
     *
     * A session becomes inactive when it has not been
     * used within this duration.
     */
    private Duration idleTimeout = Duration.ofMinutes(30);

    /**
     * Maximum lifetime of a session, regardless of activity.
     */
    private Duration maximumLifetime = Duration.ofDays(7);

    /**
     * Maximum number of active sessions per principal.
     *
     * Example: A user can have five active device sessions.
     */
    private int maximumSessionsPerPrincipal = 5;

    /**
     * Minimum interval between last-activity updates.
     *
     * Prevents writing to the database on every request.
     */
    private Duration activityUpdateInterval = Duration.ofMinutes(5);

    private final Cleanup cleanup = new Cleanup();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Duration getIdleTimeout() {
        return idleTimeout;
    }

    public void setIdleTimeout(Duration idleTimeout) {
        this.idleTimeout = idleTimeout;
    }

    public Duration getMaximumLifetime() {
        return maximumLifetime;
    }

    public void setMaximumLifetime(Duration maximumLifetime) {
        this.maximumLifetime = maximumLifetime;
    }

    public int getMaximumSessionsPerPrincipal() {
        return maximumSessionsPerPrincipal;
    }

    public void setMaximumSessionsPerPrincipal(
            int maximumSessionsPerPrincipal
    ) {
        this.maximumSessionsPerPrincipal = maximumSessionsPerPrincipal;
    }

    public Duration getActivityUpdateInterval() {
        return activityUpdateInterval;
    }

    public void setActivityUpdateInterval(
            Duration activityUpdateInterval
    ) {
        this.activityUpdateInterval = activityUpdateInterval;
    }

    public Cleanup getCleanup() {
        return cleanup;
    }

    /**
     * Configuration for expired-session cleanup.
     */
    public static class Cleanup {

        private boolean enabled = true;

        private Duration interval = Duration.ofHours(1);

        private Duration retentionPeriod = Duration.ofDays(7);

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public Duration getInterval() {
            return interval;
        }

        public void setInterval(Duration interval) {
            this.interval = interval;
        }

        public Duration getRetentionPeriod() {
            return retentionPeriod;
        }

        public void setRetentionPeriod(Duration retentionPeriod) {
            this.retentionPeriod = retentionPeriod;
        }
    }


}
