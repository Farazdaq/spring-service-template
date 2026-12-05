
package com.template.spring_service_template.infrastructureShared.filesystem.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

@ConfigurationProperties(prefix = "platform.filesystem")
public class FileStorageProperties {

    private boolean enabled = true;

    private String provider = "local";

    private final Local local = new Local();

    private final Limits limits = new Limits();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public Local getLocal() {
        return local;
    }

    public Limits getLimits() {
        return limits;
    }

    public static class Local {

        private Path root = Path.of("storage");

        public Path getRoot() {
            return root;
        }

        public void setRoot(Path root) {
            this.root = root;
        }
    }

    public static class Limits {

        private long maxFileSize = 10 * 1024 * 1024;

        private int maxFilesPerRequest = 10;

        public long getMaxFileSize() {
            return maxFileSize;
        }

        public void setMaxFileSize(long maxFileSize) {
            this.maxFileSize = maxFileSize;
        }

        public int getMaxFilesPerRequest() {
            return maxFilesPerRequest;
        }

        public void setMaxFilesPerRequest(int maxFilesPerRequest) {
            this.maxFilesPerRequest = maxFilesPerRequest;
        }
    }
}
