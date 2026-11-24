package com.template.spring_service_template.infrastructureShared.middleware.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "platform.middleware")
public class MiddlewareProperties {

    private boolean enabled = true;

    private final RequestId requestId = new RequestId();
    private final Logging logging = new Logging();
    private final Timing timing = new Timing();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public RequestId getRequestId() {
        return requestId;
    }

    public Logging getLogging() {
        return logging;
    }

    public Timing getTiming() {
        return timing;
    }

    public static class RequestId {

        private boolean enabled = true;
        private String headerName = "X-Request-ID";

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
    }

    public static class Logging {

        private boolean enabled = false;
        private boolean includeQueryString = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public boolean isIncludeQueryString() {
            return includeQueryString;
        }

        public void setIncludeQueryString(boolean includeQueryString) {
            this.includeQueryString = includeQueryString;
        }
    }

    public static class Timing {

        private boolean enabled = false;
        private boolean includeResponseHeader = true;
        private String responseHeaderName = "X-Response-Time-Ms";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public boolean isIncludeResponseHeader() {
            return includeResponseHeader;
        }

        public void setIncludeResponseHeader(boolean includeResponseHeader) {
            this.includeResponseHeader = includeResponseHeader;
        }

        public String getResponseHeaderName() {
            return responseHeaderName;
        }

        public void setResponseHeaderName(String responseHeaderName) {
            this.responseHeaderName = responseHeaderName;
        }
    }
}