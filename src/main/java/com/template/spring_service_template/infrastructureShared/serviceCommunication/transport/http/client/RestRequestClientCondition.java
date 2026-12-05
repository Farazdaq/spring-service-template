package com.template.spring_service_template.infrastructureShared.serviceCommunication.transport.http.client;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

public class RestRequestClientCondition implements Condition {

    @Override
    public boolean matches(
            ConditionContext context,
            AnnotatedTypeMetadata metadata
    ) {
        String enabled = context.getEnvironment().getProperty(
                "platform.communication.enabled",
                "true"
        );

        String transport = context.getEnvironment().getProperty(
                "platform.communication.request-transport",
                "REST"
        );

        return Boolean.parseBoolean(enabled)
                && "REST".equalsIgnoreCase(transport);
    }
}