package com.template.spring_service_template.infrastructureShared.session.resolver;

import com.template.spring_service_template.infrastructureShared.session.context.SessionContext;
import com.template.spring_service_template.infrastructureShared.session.contract.SessionService;
import com.template.spring_service_template.infrastructureShared.session.model.Session;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class DefaultSessionContextResolver implements SessionContextResolver {

    private static final String SESSION_ID_CLAIM = "sid";

    private final SessionService sessionService;

    public DefaultSessionContextResolver(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @Override
    public Optional<SessionContext> resolve(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }

        /*
         * This implementation resolves JWT-authenticated requests.
         */
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            return Optional.empty();
        }

        /*
         * Read the session ID from the validated JWT.
         */
        String sessionId = jwtAuthentication.getToken()
                .getClaimAsString(SESSION_ID_CLAIM);

        if (sessionId == null || sessionId.isBlank()) {
            return Optional.empty();
        }

        /*
         * Validate the session and record activity.
         */
        Optional<Session> session =
                sessionService.recordActivity(sessionId);

        if (session.isEmpty()) {
            return Optional.empty();
        }

        /*
         * Ensure that the JWT subject matches the session owner.
         *
         * This prevents a token for one user from being paired
         * with another user's session identifier.
         */
        if (!session.get().principal().principalId()
                .equals(authentication.getName())) {

            return Optional.empty();
        }

        return Optional.of(new SessionContext(session.get()));
    }
}