
package com.template.spring_service_template.infrastructureShared.queue.model;

import java.time.Duration;

/**
 * Configuration options used when dispatching a background job.
 *
 * These options describe how the queue should schedule and
 * contextualize the job. They are not business job payload data.
 */
public record JobOptions(

        Duration delay,

        String correlationId,

        String tenantId

) {

    public JobOptions {

        if (delay == null) {
            delay = Duration.ZERO;
        }

        if (delay.isNegative()) {
            throw new IllegalArgumentException(
                    "Job delay cannot be negative"
            );
        }
    }

    /**
     * Creates options for immediate execution.
     */
    public static JobOptions immediate() {
        return new JobOptions(
                Duration.ZERO,
                null,
                null
        );
    }

    /**
     * Creates options for delayed execution.
     */
    public static JobOptions delayed(Duration delay) {
        return new JobOptions(
                delay,
                null,
                null
        );
    }

    /**
     * Creates options with correlation information.
     */
    public JobOptions withCorrelationId(String correlationId) {
        return new JobOptions(
                delay,
                correlationId,
                tenantId
        );
    }

    /**
     * Creates options with tenant information.
     */
    public JobOptions withTenantId(String tenantId) {
        return new JobOptions(
                delay,
                correlationId,
                tenantId
        );
    }

    /**
     * Indicates whether the job should be delayed.
     */
    public boolean isDelayed() {
        return !delay.isZero();
    }
}
