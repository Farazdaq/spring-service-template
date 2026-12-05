
package com.template.spring_service_template.infrastructureShared.queue.provider.jobrunr;

import com.template.spring_service_template.infrastructureShared.job.contract.PlatformJob;
import com.template.spring_service_template.infrastructureShared.queue.contract.JobDispatcher;
import com.template.spring_service_template.infrastructureShared.queue.model.JobOptions;

import org.jobrunr.jobs.context.JobContext;
import org.jobrunr.scheduling.JobScheduler;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Objects;

@Component
public class JobRunrJobDispatcher implements JobDispatcher {

    private final JobScheduler jobScheduler;
    private final PlatformJobHandlerRegistry handlerRegistry;
    private final PlatformJobExecutor jobExecutor;

    public JobRunrJobDispatcher(
            JobScheduler jobScheduler,
            PlatformJobHandlerRegistry handlerRegistry,
            PlatformJobExecutor jobExecutor
    ) {

        this.jobScheduler = jobScheduler;
        this.handlerRegistry = handlerRegistry;
        this.jobExecutor = jobExecutor;
    }

    /**
     * Dispatches a job for immediate execution.
     */
    @Override
    public String enqueue(PlatformJob job) {

        return enqueue(
                job,
                JobOptions.immediate()
        );
    }

    /**
     * Dispatches a job using the supplied options.
     */
    @Override
    public String enqueue(
            PlatformJob job,
            JobOptions options
    ) {

        Objects.requireNonNull(
                job,
                "Job cannot be null"
        );

        Objects.requireNonNull(
                options,
                "Job options cannot be null"
        );

        String jobTypeName =
                handlerRegistry.getJobTypeName(job);

        String payload =
                handlerRegistry.serialize(job);

        String correlationId =
                options.correlationId();

        String tenantId =
                options.tenantId();

        if (options.isDelayed()) {

            var jobId = jobScheduler.schedule(
                    Instant.now().plus(options.delay()),
                    () -> jobExecutor.execute(
                            jobTypeName,
                            payload,
                            correlationId,
                            tenantId,
                            JobContext.Null
                    )
            );

            return jobId.toString();
        }

        var jobId = jobScheduler.enqueue(
                () -> jobExecutor.execute(
                        jobTypeName,
                        payload,
                        correlationId,
                        tenantId,
                        JobContext.Null
                )
        );

        return jobId.toString();
    }
}
