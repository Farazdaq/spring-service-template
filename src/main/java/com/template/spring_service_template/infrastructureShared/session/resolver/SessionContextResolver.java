package com.template.spring_service_template.infrastructureShared.session.resolver;

import com.template.spring_service_template.infrastructureShared.session.context.SessionContext;

import org.springframework.security.core.Authentication;

import java.util.Optional;

public interface SessionContextResolver {

    Optional<SessionContext> resolve(Authentication authentication);
}