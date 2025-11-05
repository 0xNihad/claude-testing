package com.ai.orchestrator.core;

import com.ai.orchestrator.model.AIRequest;
import com.ai.orchestrator.model.AIResponse;

import java.util.concurrent.CompletableFuture;

/**
 * Interface for AI provider implementations
 */
public interface AIProvider {

    /**
     * Send a request to the AI provider
     * @param request The AI request
     * @return CompletableFuture containing the response
     */
    CompletableFuture<AIResponse> sendRequest(AIRequest request);

    /**
     * Get the provider name
     * @return Provider name (e.g., "anthropic", "openai", "local")
     */
    String getProviderName();

    /**
     * Check if the provider is available
     * @return true if the provider is available
     */
    boolean isAvailable();

    /**
     * Get the current rate limit remaining
     * @return Number of requests remaining before rate limit
     */
    int getRateLimitRemaining();

    /**
     * Close resources and cleanup
     */
    void close();
}
