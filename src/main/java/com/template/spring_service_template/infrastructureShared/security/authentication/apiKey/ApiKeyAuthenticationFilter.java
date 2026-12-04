package com.template.spring_service_template.infrastructureShared.security.authentication.apiKey;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;

import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Enumeration;

public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    private final AuthenticationManager authenticationManager;

    private final AuthenticationEntryPoint authenticationEntryPoint;

    private final String headerName;

    public ApiKeyAuthenticationFilter(
            AuthenticationManager authenticationManager,
            AuthenticationEntryPoint authenticationEntryPoint,
            String headerName
    ) {

        this.authenticationManager = authenticationManager;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.headerName = headerName;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String presentedApiKey = request.getHeader(headerName);

        if (presentedApiKey == null) {

            filterChain.doFilter(request, response);
            return;
        }

        try {

            validateSingleHeader(request);

            rejectConflictingCredentials(request);

            if (presentedApiKey.isBlank()) {
                throw new BadCredentialsException("Invalid API key.");
            }

            ApiKeyAuthentication authenticationRequest =
                    new ApiKeyAuthentication(presentedApiKey);

            authenticationRequest.setDetails(
                    new WebAuthenticationDetailsSource()
                            .buildDetails(request)
            );

            Authentication authenticated =
                    authenticationManager.authenticate(
                            authenticationRequest
                    );

            SecurityContext context =
                    SecurityContextHolder.createEmptyContext();

            context.setAuthentication(authenticated);

            SecurityContextHolder.setContext(context);

        } catch (AuthenticationException exception) {

            SecurityContextHolder.clearContext();

            authenticationEntryPoint.commence(
                    request,
                    response,
                    exception
            );

            return;
        }

        // Run the remaining security filters and application.
        filterChain.doFilter(request, response);
    }

    private void validateSingleHeader(HttpServletRequest request) {

        Enumeration<String> values =
                request.getHeaders(headerName);

        if (values == null || !values.hasMoreElements()) {
            throw new BadCredentialsException("Invalid API key.");
        }

        values.nextElement();

        if (values.hasMoreElements()) {
            throw new BadCredentialsException("Invalid API key.");
        }
    }

    private void rejectConflictingCredentials(
            HttpServletRequest request
    ) {

        String authorization =
                request.getHeader("Authorization");

        if (authorization != null && !authorization.isBlank()) {

            throw new BadCredentialsException(
                    "Provide only one authentication credential."
            );
        }
    }
}