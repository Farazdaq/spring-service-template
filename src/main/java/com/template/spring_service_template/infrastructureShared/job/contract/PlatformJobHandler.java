package com.template.spring_service_template.infrastructureShared.job.contract;

import com.template.spring_service_template.infrastructureShared.job.model.JobExecutionContext;

/**
 * Executes a specific type of background job.
 *
 * @param <T> the job type handled by this implementation
 */
public interface PlatformJobHandler<T extends PlatformJob> {

    /**
     * Returns the exact job class handled by this handler.
     */
    Class<T> jobType();

    /**
     * Executes the background job.
     *
     * @param job the job data
     * @param context execution metadata
     * @throws Exception when execution fails
     */
    void handle(
            T job,
            JobExecutionContext context
    ) throws Exception;
}