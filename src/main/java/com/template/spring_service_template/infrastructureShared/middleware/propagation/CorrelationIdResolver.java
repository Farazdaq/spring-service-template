package com.template.spring_service_template.infrastructureShared.middleware.propagation;

import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.regex.Pattern;

@Component
public class CorrelationIdResolver {

    private static final Pattern VALID_ID =
            Pattern.compile("^[a-zA-Z0-9._-]{1,100}$");

    public String resolve(String incomingCorrelationId) {

        if (incomingCorrelationId != null
                && VALID_ID.matcher(incomingCorrelationId).matches()) {

            return incomingCorrelationId;
        }

        return UUID.randomUUID().toString();
    }
}