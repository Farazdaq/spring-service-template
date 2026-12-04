package com.template.spring_service_template.infrastructureShared.security.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "platform.security")
public class SecurityProperties {

    private boolean enabled = true;
    private final Jwt jwt = new Jwt();
    private final ApiKey apiKey = new ApiKey();
    private final Mtls mtls = new Mtls();
    /*
     * Endpoints that do not require authentication.
     * Keep this list small.
     */
    private List<String> publicPaths = new ArrayList<>(
            List.of("/actuator/health", "/actuator/health/**")
    );

    /*
     * CSRF protection is disabled by default because
     * this configuration targets stateless APIs using
     * Authorization headers rather than browser cookies.
     */
    private boolean csrfEnabled = false;

    private final Cors cors = new Cors();

    private final Headers headers = new Headers();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public List<String> getPublicPaths() {
        return publicPaths;
    }

    public void setPublicPaths(List<String> publicPaths) {
        this.publicPaths = publicPaths;
    }

    public boolean isCsrfEnabled() {
        return csrfEnabled;
    }

    public void setCsrfEnabled(boolean csrfEnabled) {
        this.csrfEnabled = csrfEnabled;
    }
    public Jwt getJwt() {
        return jwt;
    }
    public Mtls getMtls() {
        return mtls;
    }

    public ApiKey getApiKey() {
        return apiKey;
    }

    public Cors getCors() {
        return cors;
    }

    public Headers getHeaders() {
        return headers;
    }

    public static class Cors {

        private boolean enabled = false;

        private List<String> allowedOrigins = new ArrayList<>();

        private List<String> allowedMethods = new ArrayList<>(
                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        );

        private List<String> allowedHeaders = new ArrayList<>(
                List.of(
                        "Authorization",
                        "Content-Type",
                        "X-API-Key",
                        "X-Request-ID",
                        "X-Correlation-ID"
                )
        );

        private List<String> exposedHeaders = new ArrayList<>(
                List.of(
                        "X-Request-ID",
                        "X-Correlation-ID",
                        "X-Response-Time-Ms"
                )
        );

        private boolean allowCredentials = false;

        private long maxAge = 3600;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }

        public List<String> getAllowedMethods() {
            return allowedMethods;
        }

        public void setAllowedMethods(List<String> allowedMethods) {
            this.allowedMethods = allowedMethods;
        }

        public List<String> getAllowedHeaders() {
            return allowedHeaders;
        }

        public void setAllowedHeaders(List<String> allowedHeaders) {
            this.allowedHeaders = allowedHeaders;
        }

        public List<String> getExposedHeaders() {
            return exposedHeaders;
        }

        public void setExposedHeaders(List<String> exposedHeaders) {
            this.exposedHeaders = exposedHeaders;
        }

        public boolean isAllowCredentials() {
            return allowCredentials;
        }

        public void setAllowCredentials(boolean allowCredentials) {
            this.allowCredentials = allowCredentials;
        }

        public long getMaxAge() {
            return maxAge;
        }

        public void setMaxAge(long maxAge) {
            this.maxAge = maxAge;
        }
    }

    public static class Headers {

        private boolean hstsEnabled = true;

        private long hstsMaxAge = 31536000;

        private boolean hstsIncludeSubDomains = false;

        public boolean isHstsEnabled() {
            return hstsEnabled;
        }

        public void setHstsEnabled(boolean hstsEnabled) {
            this.hstsEnabled = hstsEnabled;
        }

        public long getHstsMaxAge() {
            return hstsMaxAge;
        }

        public void setHstsMaxAge(long hstsMaxAge) {
            this.hstsMaxAge = hstsMaxAge;
        }

        public boolean isHstsIncludeSubDomains() {
            return hstsIncludeSubDomains;
        }

        public void setHstsIncludeSubDomains(boolean hstsIncludeSubDomains) {
            this.hstsIncludeSubDomains = hstsIncludeSubDomains;
        }
    }

    public static class Jwt {

        private boolean enabled = false;

        private String issuerUri;

        private String jwkSetUri;

        private String audience;

        private long clockSkewSeconds = 60;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getIssuerUri() {
            return issuerUri;
        }



        public void setIssuerUri(String issuerUri) {
            this.issuerUri = issuerUri;
        }

        public String getJwkSetUri() {
            return jwkSetUri;
        }

        public void setJwkSetUri(String jwkSetUri) {
            this.jwkSetUri = jwkSetUri;
        }

        public String getAudience() {
            return audience;
        }

        public void setAudience(String audience) {
            this.audience = audience;
        }

        public long getClockSkewSeconds() {
            return clockSkewSeconds;
        }

        public void setClockSkewSeconds(long clockSkewSeconds) {
            this.clockSkewSeconds = clockSkewSeconds;
        }
    }

    public static class ApiKey {

        private boolean enabled = false;

        private String headerName = "X-API-Key";

        private String activePepperVersion = "v1";

        private Map<String, String> peppers = new HashMap<>();

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getHeaderName() {
            return headerName;
        }

        public void setHeaderName(String headerName) {
            this.headerName = headerName;
        }

        public String getActivePepperVersion() {
            return activePepperVersion;
        }

        public void setActivePepperVersion(String activePepperVersion) {
            this.activePepperVersion = activePepperVersion;
        }

        public Map<String, String> getPeppers() {
            return peppers;
        }

        public void setPeppers(Map<String, String> peppers) {
            this.peppers = peppers;
        }
    }


    public static class Mtls {

        private boolean enabled = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}
