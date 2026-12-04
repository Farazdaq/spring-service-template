
package com.template.spring_service_template.infrastructureShared.security.handler.entrypoint;

import com.template.spring_service_template.infrastructureShared.security.handler.error.SecurityErrorCode;
import com.template.spring_service_template.infrastructureShared.security.handler.error.SecurityErrorResponseWriter;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;

public class PlatformAuthenticationEntryPoint
        implements AuthenticationEntryPoint {

    private final SecurityErrorResponseWriter responseWriter;

    public PlatformAuthenticationEntryPoint(
            SecurityErrorResponseWriter responseWriter
    ) {
        this.responseWriter = responseWriter;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException, ServletException {

        responseWriter.write(
                request,
                response,
                HttpStatus.UNAUTHORIZED,
                SecurityErrorCode.AUTHENTICATION_REQUIRED,
                "Authentication is required to access this resource."
        );
    }
}
