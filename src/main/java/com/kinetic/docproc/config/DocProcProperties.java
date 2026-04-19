package com.kinetic.docproc.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "docproc")
public class DocProcProperties {

    private int defaultBatchSize = 5;
    private String defaultSourceFolder = "./test-data";
    private final Executor executor = new Executor();

    public int getDefaultBatchSize() {
        return defaultBatchSize;
    }

    public void setDefaultBatchSize(int defaultBatchSize) {
        this.defaultBatchSize = defaultBatchSize;
    }

    public String getDefaultSourceFolder() {
        return defaultSourceFolder;
    }

    public void setDefaultSourceFolder(String defaultSourceFolder) {
        this.defaultSourceFolder = defaultSourceFolder;
    }

    public Executor getExecutor() {
        return executor;
    }

    public static class Executor {
        private int corePoolSize = 4;
        private int maxPoolSize = 8;
        private int queueCapacity = 100;

        public int getCorePoolSize() {
            return corePoolSize;
        }

        public void setCorePoolSize(int corePoolSize) {
            this.corePoolSize = corePoolSize;
        }

        public int getMaxPoolSize() {
            return maxPoolSize;
        }

        public void setMaxPoolSize(int maxPoolSize) {
            this.maxPoolSize = maxPoolSize;
        }

        public int getQueueCapacity() {
            return queueCapacity;
        }

        public void setQueueCapacity(int queueCapacity) {
            this.queueCapacity = queueCapacity;
        }
    }
}
