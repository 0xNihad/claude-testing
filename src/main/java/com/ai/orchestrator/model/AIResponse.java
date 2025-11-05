package com.ai.orchestrator.model;

import java.util.HashMap;
import java.util.Map;

public class AIResponse {
    private final String content;
    private final String provider;
    private final String model;
    private final int tokensUsed;
    private final long responseTimeMs;
    private final Map<String, Object> metadata;

    private AIResponse(Builder builder) {
        this.content = builder.content;
        this.provider = builder.provider;
        this.model = builder.model;
        this.tokensUsed = builder.tokensUsed;
        this.responseTimeMs = builder.responseTimeMs;
        this.metadata = builder.metadata;
    }

    public String getContent() {
        return content;
    }

    public String getProvider() {
        return provider;
    }

    public String getModel() {
        return model;
    }

    public int getTokensUsed() {
        return tokensUsed;
    }

    public long getResponseTimeMs() {
        return responseTimeMs;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String content;
        private String provider;
        private String model;
        private int tokensUsed;
        private long responseTimeMs;
        private Map<String, Object> metadata = new HashMap<>();

        public Builder content(String content) {
            this.content = content;
            return this;
        }

        public Builder provider(String provider) {
            this.provider = provider;
            return this;
        }

        public Builder model(String model) {
            this.model = model;
            return this;
        }

        public Builder tokensUsed(int tokensUsed) {
            this.tokensUsed = tokensUsed;
            return this;
        }

        public Builder responseTimeMs(long responseTimeMs) {
            this.responseTimeMs = responseTimeMs;
            return this;
        }

        public Builder addMetadata(String key, Object value) {
            this.metadata.put(key, value);
            return this;
        }

        public AIResponse build() {
            return new AIResponse(this);
        }
    }

    @Override
    public String toString() {
        return String.format("AIResponse{provider='%s', model='%s', tokens=%d, responseTime=%dms}",
                provider, model, tokensUsed, responseTimeMs);
    }
}
