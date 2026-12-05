
package com.template.spring_service_template.infrastructureShared.queue.provider.jobrunr;

import com.template.spring_service_template.infrastructureShared.job.model.JobExecutionContext;

import org.jobrunr.jobs.context.JobContext;
import org.springframework.stereotype.Component;

@Component
public class PlatformJobExecutor {

    private final PlatformJobHandlerRegistry handlerRegistry;

    public PlatformJobExecutor(
            PlatformJobHandlerRegistry handlerRegistry
    ) {
        this.handlerRegistry = handlerRegistry;
    }

    /**
     * Entry point invoked by JobRunr workers.
     */
    public void execute(
            String jobTypeName,
            String payload,
            String correlationId,
            String tenantId,
            JobContext jobContext
    ) throws Exception {

        String jobId = jobContext.getJobId().toString();

        int attempt = jobContext.currentRetry() + 1;

        JobExecutionContext context =
                new JobExecutionContext(
                        jobId,
                        attempt,
                        correlationId,
                        tenantId
                );

        handlerRegistry.execute(
                jobTypeName,
                payload,
                context
        );
    }
}
