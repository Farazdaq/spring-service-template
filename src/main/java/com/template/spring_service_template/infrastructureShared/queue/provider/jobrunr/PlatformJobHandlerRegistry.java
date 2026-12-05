
package com.template.spring_service_template.infrastructureShared.queue.provider.jobrunr;

import com.template.spring_service_template.infrastructureShared.job.contract.PlatformJob;
import com.template.spring_service_template.infrastructureShared.job.contract.PlatformJobHandler;
import com.template.spring_service_template.infrastructureShared.job.model.JobExecutionContext;

import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class PlatformJobHandlerRegistry {

    private final Map<String, PlatformJobHandler<?>> handlers;
    private final ObjectMapper objectMapper;

    public PlatformJobHandlerRegistry(
            List<PlatformJobHandler<?>> jobHandlers,
            ObjectMapper objectMapper
    ) {

        this.objectMapper = objectMapper;
        this.handlers = new HashMap<>();

        for (PlatformJobHandler<?> handler : jobHandlers) {

            String jobType = handler.jobType().getName();

            PlatformJobHandler<?> existing =
                    handlers.putIfAbsent(jobType, handler);

            if (existing != null) {
                throw new IllegalStateException(
                        "Multiple handlers registered for job type: "
                                + jobType
                );
            }
        }
    }

    /**
     * Returns the registered job type name.
     */
    public String getJobTypeName(PlatformJob job) {

        if (job == null) {
            throw new IllegalArgumentException(
                    "Job cannot be null"
            );
        }

        String jobType = job.getClass().getName();

        if (!handlers.containsKey(jobType)) {
            throw new IllegalArgumentException(
                    "No handler registered for job type: " + jobType
            );
        }

        return jobType;
    }

    /**
     * Serializes a registered job into JSON.
     */
    public String serialize(PlatformJob job) {

        getJobTypeName(job);

        try {
            return objectMapper.writeValueAsString(job);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Failed to serialize job: "
                            + job.getClass().getName(),
                    exception
            );
        }
    }

    /**
     * Reconstructs and executes a registered job.
     */
    public void execute(
            String jobTypeName,
            String payload,
            JobExecutionContext context
    ) throws Exception {

        PlatformJobHandler<?> handler = handlers.get(jobTypeName);

        if (handler == null) {
            throw new IllegalStateException(
                    "No handler registered for job type: "
                            + jobTypeName
            );
        }

        executeHandler(
                handler,
                payload,
                context
        );
    }

    /**
     * Executes a handler using its declared job type.
     */
    private <T extends PlatformJob> void executeTyped(
            PlatformJobHandler<T> handler,
            String payload,
            JobExecutionContext context
    ) throws Exception {

        T job = objectMapper.readValue(
                payload,
                handler.jobType()
        );

        handler.handle(job, context);
    }

    /**
     * Bridges the wildcard handler type to its actual job type.
     */
    @SuppressWarnings("unchecked")
    private void executeHandler(
            PlatformJobHandler<?> handler,
            String payload,
            JobExecutionContext context
    ) throws Exception {

        PlatformJobHandler<PlatformJob> typedHandler =
                (PlatformJobHandler<PlatformJob>) handler;

        executeTyped(
                typedHandler,
                payload,
                context
        );
    }
}
