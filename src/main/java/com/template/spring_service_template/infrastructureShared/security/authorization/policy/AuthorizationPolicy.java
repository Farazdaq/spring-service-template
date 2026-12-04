package com.template.spring_service_template.infrastructureShared.security.authorization.policy;

import com.template.spring_service_template.infrastructureShared.security.authorization.attribute.ResourceAttributes;
import com.template.spring_service_template.infrastructureShared.security.authorization.context.AuthorizationContext;

public interface AuthorizationPolicy {

    PolicyDecision evaluate(
            AuthorizationContext context,
            ResourceAttributes resource
    );
}