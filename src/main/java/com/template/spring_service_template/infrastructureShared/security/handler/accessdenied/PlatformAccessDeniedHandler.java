
package com.template.spring_service_template.infrastructureShared.security.handler.accessdenied;

import com.template.spring_service_template.infrastructureShared.security.handler.error.SecurityErrorCode;
import com.template.spring_service_template.infrastructureShared.security.handler.error.SecurityErrorResponseWriter;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;

public class PlatformAccessDeniedHandler
        implements AccessDeniedHandler {

    private final SecurityErrorResponseWriter responseWriter;

    public PlatformAccessDeniedHandler(
            SecurityErrorResponseWriter responseWriter
    ) {
        this.responseWriter = responseWriter;
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException, ServletException {

        responseWriter.write(
                request,
                response,
                HttpStatus.FORBIDDEN,
                SecurityErrorCode.ACCESS_DENIED,
                "You do not have permission to perform this operation."
        );
    }
}
