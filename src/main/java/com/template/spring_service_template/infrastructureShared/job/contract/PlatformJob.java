
package com.template.spring_service_template.infrastructureShared.job.contract;

/**
 * Marker interface for all background jobs in the application.
 *
 * A job represents a unit of business work that should be
 * executed outside the current request lifecycle.
 *
 * Implementations should contain data only.
 * They must not contain Spring services, repositories,
 * database entities, file streams, or infrastructure clients.
 */
public interface PlatformJob {
}
