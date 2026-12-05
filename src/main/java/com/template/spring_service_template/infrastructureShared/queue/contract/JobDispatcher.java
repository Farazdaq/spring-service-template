
package com.template.spring_service_template.infrastructureShared.queue.contract;

import com.template.spring_service_template.infrastructureShared.job.contract.PlatformJob;
import com.template.spring_service_template.infrastructureShared.queue.model.JobOptions;

/**
 * Public contract for dispatching background jobs.
 *
 * Business modules depend on this interface rather than
 * directly depending on a queue provider.
 */
public interface JobDispatcher {

    /**
     * Dispatches a job for immediate execution.
     *
     * @param job background job payload
     * @return unique identifier of the submitted job
     */
    String enqueue(PlatformJob job);

    /**
     * Dispatches a job using the supplied options.
     *
     * @param job background job payload
     * @param options scheduling and execution options
     * @return unique identifier of the submitted job
     */
    String enqueue(
            PlatformJob job,
            JobOptions options
    );
}
