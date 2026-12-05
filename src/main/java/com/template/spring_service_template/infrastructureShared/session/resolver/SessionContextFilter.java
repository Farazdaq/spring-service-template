package com.template.spring_service_template.infrastructureShared.session.resolver;

import com.template.spring_service_template.infrastructureShared.session.context.PlatformSessionContextHolder;
import com.template.spring_service_template.infrastructureShared.session.context.SessionContext;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
public class SessionContextFilter extends OncePerRequestFilter {

    private final SessionContextResolver sessionContextResolver;

    public SessionContextFilter(
            SessionContextResolver sessionContextResolver
    ) {
        this.sessionContextResolver = sessionContextResolver;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        try {

            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            /*
             * Only resolve sessions for JWT-authenticated requests.
             */
            if (authentication instanceof JwtAuthenticationToken jwtAuthentication
                    && authentication.isAuthenticated()) {

                String sessionId = jwtAuthentication.getToken()
                        .getClaimAsString("sid");

                /*
                 * Tokens without a session ID do not receive
                 * a session context through this filter.
                 *
                 * This allows other authentication types or
                 * existing non-session JWTs to be handled separately.
                 */
                if (sessionId != null && !sessionId.isBlank()) {

                    Optional<SessionContext> context =
                            sessionContextResolver.resolve(authentication);

                    /*
                     * A supplied session ID that cannot be resolved
                     * must not be allowed to continue as a valid
                     * session-backed request.
                     */
                    if (context.isEmpty()) {
                        response.sendError(
                                HttpServletResponse.SC_UNAUTHORIZED,
                                "Invalid or expired session."
                        );
                        return;
                    }

                    PlatformSessionContextHolder.setContext(
                            context.get()
                    );
                }
            }

            filterChain.doFilter(request, response);

        } finally {

            /*
             * Always clear the context.
             *
             * This is essential because servlet containers
             * reuse threads for multiple requests.
             */
            PlatformSessionContextHolder.clearContext();
        }
    }
}