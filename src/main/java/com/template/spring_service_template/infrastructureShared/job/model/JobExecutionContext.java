package com.template.spring_service_template.infrastructureShared.job.model;

import java.util.Objects;

/**
 * Runtime information about a background job execution.
 *
 * This object is created by the queue infrastructure.
 * It is not part of the job payload.
 */
public record JobExecutionContext(

        String jobId,

        int attempt,

        String correlationId,

        String tenantId

) {

    public JobExecutionContext {

        Objects.requireNonNull(
                jobId,
                "Job ID cannot be null"
        );

        if (jobId.isBlank()) {
            throw new IllegalArgumentException(
                    "Job ID cannot be blank"
            );
        }

        if (attempt < 1) {
            throw new IllegalArgumentException(
                    "Attempt must be at least 1"
            );
        }
    }
}