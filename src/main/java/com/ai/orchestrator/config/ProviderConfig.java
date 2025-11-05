package com.ai.orchestrator.config;

import java.util.HashMap;
import java.util.Map;

public class ProviderConfig {
    private final String providerName;
    private final String apiKey;
    private final String baseUrl;
    private final int maxRequestsPerMinute;
    private final int maxRetries;
    private final long retryDelayMs;
    private final int timeoutSeconds;
    private final Map<String, String> additionalHeaders;
    private final int priority;

    private ProviderConfig(Builder builder) {
        this.providerName = builder.providerName;
        this.apiKey = builder.apiKey;
        this.baseUrl = builder.baseUrl;
        this.maxRequestsPerMinute = builder.maxRequestsPerMinute;
        this.maxRetries = builder.maxRetries;
        this.retryDelayMs = builder.retryDelayMs;
        this.timeoutSeconds = builder.timeoutSeconds;
        this.additionalHeaders = builder.additionalHeaders;
        this.priority = builder.priority;
    }

    public String getProviderName() {
        return providerName;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public int getMaxRequestsPerMinute() {
        return maxRequestsPerMinute;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public long getRetryDelayMs() {
        return retryDelayMs;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public Map<String, String> getAdditionalHeaders() {
        return additionalHeaders;
    }

    public int getPriority() {
        return priority;
    }

    public static Builder builder(String providerName) {
        return new Builder(providerName);
    }

    public static class Builder {
        private final String providerName;
        private String apiKey;
        private String baseUrl;
        private int maxRequestsPerMinute = 60;
        private int maxRetries = 3;
        private long retryDelayMs = 1000;
        private int timeoutSeconds = 60;
        private Map<String, String> additionalHeaders = new HashMap<>();
        private int priority = 1;

        public Builder(String providerName) {
            this.providerName = providerName;
        }

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder maxRequestsPerMinute(int maxRequestsPerMinute) {
            this.maxRequestsPerMinute = maxRequestsPerMinute;
            return this;
        }

        public Builder maxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
            return this;
        }

        public Builder retryDelayMs(long retryDelayMs) {
            this.retryDelayMs = retryDelayMs;
            return this;
        }

        public Builder timeoutSeconds(int timeoutSeconds) {
            this.timeoutSeconds = timeoutSeconds;
            return this;
        }

        public Builder addHeader(String key, String value) {
            this.additionalHeaders.put(key, value);
            return this;
        }

        public Builder priority(int priority) {
            this.priority = priority;
            return this;
        }

        public ProviderConfig build() {
            return new ProviderConfig(this);
        }
    }
}
