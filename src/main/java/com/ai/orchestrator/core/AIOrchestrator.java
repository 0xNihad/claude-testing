package com.ai.orchestrator.core;

import com.ai.orchestrator.model.AIRequest;
import com.ai.orchestrator.model.AIResponse;
import com.ai.orchestrator.strategy.LoadBalancingStrategy;
import com.ai.orchestrator.strategy.RoundRobinStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Main orchestrator for managing AI provider requests
 */
public class AIOrchestrator {
    private static final Logger logger = LoggerFactory.getLogger(AIOrchestrator.class);

    private final List<AIProvider> providers;
    private final LoadBalancingStrategy loadBalancingStrategy;
    private final int maxRetries;
    private final long retryDelayMs;

    private AIOrchestrator(Builder builder) {
        this.providers = new CopyOnWriteArrayList<>(builder.providers);
        this.loadBalancingStrategy = builder.loadBalancingStrategy;
        this.maxRetries = builder.maxRetries;
        this.retryDelayMs = builder.retryDelayMs;
    }

    /**
     * Send an AI request with automatic provider selection and retry logic
     */
    public CompletableFuture<AIResponse> sendRequest(AIRequest request) {
        return sendRequestWithRetry(request, 0);
    }

    private CompletableFuture<AIResponse> sendRequestWithRetry(AIRequest request, int attemptNumber) {
        if (attemptNumber >= maxRetries) {
            return CompletableFuture.failedFuture(
                    new RuntimeException("Max retries exceeded after " + attemptNumber + " attempts")
            );
        }

        AIProvider provider = loadBalancingStrategy.selectProvider(providers);
        if (provider == null) {
            return CompletableFuture.failedFuture(
                    new RuntimeException("No available providers")
            );
        }

        logger.info("Sending request to provider: {} (attempt {})", provider.getProviderName(), attemptNumber + 1);

        return provider.sendRequest(request)
                .exceptionally(error -> {
                    logger.warn("Request failed on provider {}: {}", provider.getProviderName(), error.getMessage());
                    return null;
                })
                .thenCompose(response -> {
                    if (response != null) {
                        return CompletableFuture.completedFuture(response);
                    }

                    // Retry with exponential backoff
                    long delay = retryDelayMs * (long) Math.pow(2, attemptNumber);
                    logger.info("Retrying in {}ms...", delay);

                    return CompletableFuture.runAsync(() -> {
                        try {
                            Thread.sleep(delay);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }).thenCompose(v -> sendRequestWithRetry(request, attemptNumber + 1));
                });
    }

    /**
     * Add a provider to the orchestrator
     */
    public void addProvider(AIProvider provider) {
        providers.add(provider);
        logger.info("Added provider: {}", provider.getProviderName());
    }

    /**
     * Remove a provider from the orchestrator
     */
    public void removeProvider(String providerName) {
        providers.removeIf(p -> p.getProviderName().equals(providerName));
        logger.info("Removed provider: {}", providerName);
    }

    /**
     * Get list of all providers
     */
    public List<AIProvider> getProviders() {
        return new ArrayList<>(providers);
    }

    /**
     * Shutdown all providers
     */
    public void shutdown() {
        logger.info("Shutting down orchestrator...");
        providers.forEach(AIProvider::close);
        providers.clear();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private List<AIProvider> providers = new ArrayList<>();
        private LoadBalancingStrategy loadBalancingStrategy = new RoundRobinStrategy();
        private int maxRetries = 3;
        private long retryDelayMs = 1000;

        public Builder addProvider(AIProvider provider) {
            this.providers.add(provider);
            return this;
        }

        public Builder loadBalancingStrategy(LoadBalancingStrategy strategy) {
            this.loadBalancingStrategy = strategy;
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

        public AIOrchestrator build() {
            if (providers.isEmpty()) {
                throw new IllegalStateException("At least one provider must be configured");
            }
            return new AIOrchestrator(this);
        }
    }
}
