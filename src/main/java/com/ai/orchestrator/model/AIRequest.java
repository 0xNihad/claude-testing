package com.ai.orchestrator.model;

import java.util.HashMap;
import java.util.Map;

public class AIRequest {
    private final String prompt;
    private final String model;
    private final int maxTokens;
    private final double temperature;
    private final Map<String, Object> additionalParams;

    private AIRequest(Builder builder) {
        this.prompt = builder.prompt;
        this.model = builder.model;
        this.maxTokens = builder.maxTokens;
        this.temperature = builder.temperature;
        this.additionalParams = builder.additionalParams;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getModel() {
        return model;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public double getTemperature() {
        return temperature;
    }

    public Map<String, Object> getAdditionalParams() {
        return additionalParams;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String prompt;
        private String model = "default";
        private int maxTokens = 1024;
        private double temperature = 0.7;
        private Map<String, Object> additionalParams = new HashMap<>();

        public Builder prompt(String prompt) {
            this.prompt = prompt;
            return this;
        }

        public Builder model(String model) {
            this.model = model;
            return this;
        }

        public Builder maxTokens(int maxTokens) {
            this.maxTokens = maxTokens;
            return this;
        }

        public Builder temperature(double temperature) {
            this.temperature = temperature;
            return this;
        }

        public Builder addParam(String key, Object value) {
            this.additionalParams.put(key, value);
            return this;
        }

        public AIRequest build() {
            if (prompt == null || prompt.isEmpty()) {
                throw new IllegalArgumentException("Prompt cannot be null or empty");
            }
            return new AIRequest(this);
        }
    }
}
