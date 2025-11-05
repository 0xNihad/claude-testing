package com.ai.orchestrator;

import com.ai.orchestrator.config.ProviderConfig;
import com.ai.orchestrator.core.AIOrchestrator;
import com.ai.orchestrator.core.AIProvider;
import com.ai.orchestrator.model.AIRequest;
import com.ai.orchestrator.model.AIResponse;
import com.ai.orchestrator.providers.AnthropicProvider;
import com.ai.orchestrator.providers.OpenAIProvider;
import com.ai.orchestrator.providers.LocalModelProvider;
import com.ai.orchestrator.strategy.PriorityStrategy;
import com.ai.orchestrator.strategy.RoundRobinStrategy;

import java.util.concurrent.CompletableFuture;

/**
 * Example usage of the AI Orchestrator
 */
public class Example {

    public static void main(String[] args) {
        // Example 1: Simple setup with Anthropic (Claude)
        simpleExample();

        // Example 2: Multi-provider setup with load balancing
        multiProviderExample();

        // Example 3: Priority-based routing
        priorityBasedExample();
    }

    /**
     * Simple example with a single provider
     */
    private static void simpleExample() {
        System.out.println("=== Simple Example ===\n");

        // Configure Anthropic provider
        ProviderConfig anthropicConfig = ProviderConfig.builder("anthropic")
                .apiKey("your-anthropic-api-key-here")
                .maxRequestsPerMinute(50)
                .maxRetries(3)
                .build();

        AIProvider anthropicProvider = new AnthropicProvider(anthropicConfig);

        // Create orchestrator
        AIOrchestrator orchestrator = AIOrchestrator.builder()
                .addProvider(anthropicProvider)
                .maxRetries(3)
                .retryDelayMs(1000)
                .build();

        // Create and send request
        AIRequest request = AIRequest.builder()
                .prompt("What is the capital of France?")
                .maxTokens(100)
                .temperature(0.7)
                .build();

        CompletableFuture<AIResponse> future = orchestrator.sendRequest(request);

        future.thenAccept(response -> {
            System.out.println("Response: " + response.getContent());
            System.out.println("Provider: " + response.getProvider());
            System.out.println("Tokens used: " + response.getTokensUsed());
            System.out.println("Response time: " + response.getResponseTimeMs() + "ms\n");
        }).exceptionally(error -> {
            System.err.println("Error: " + error.getMessage());
            return null;
        });

        // Wait for completion (in real app, handle async properly)
        future.join();

        orchestrator.shutdown();
    }

    /**
     * Multi-provider example with round-robin load balancing
     */
    private static void multiProviderExample() {
        System.out.println("=== Multi-Provider Example ===\n");

        // Configure multiple providers
        ProviderConfig anthropicConfig = ProviderConfig.builder("anthropic")
                .apiKey("your-anthropic-api-key")
                .maxRequestsPerMinute(50)
                .build();

        ProviderConfig openaiConfig = ProviderConfig.builder("openai")
                .apiKey("your-openai-api-key")
                .maxRequestsPerMinute(60)
                .build();

        ProviderConfig localConfig = ProviderConfig.builder("local")
                .baseUrl("http://localhost:11434")  // Ollama default
                .maxRequestsPerMinute(100)
                .build();

        // Create orchestrator with multiple providers
        AIOrchestrator orchestrator = AIOrchestrator.builder()
                .addProvider(new AnthropicProvider(anthropicConfig))
                .addProvider(new OpenAIProvider(openaiConfig))
                .addProvider(new LocalModelProvider(localConfig))
                .loadBalancingStrategy(new RoundRobinStrategy())
                .maxRetries(5)
                .build();

        // Send multiple requests - they'll be distributed across providers
        for (int i = 0; i < 5; i++) {
            AIRequest request = AIRequest.builder()
                    .prompt("Generate a random fact about " + (i + 1))
                    .maxTokens(150)
                    .build();

            orchestrator.sendRequest(request)
                    .thenAccept(response -> {
                        System.out.println("Provider used: " + response.getProvider());
                        System.out.println("Response: " + response.getContent());
                        System.out.println("---");
                    })
                    .exceptionally(error -> {
                        System.err.println("Request failed: " + error.getMessage());
                        return null;
                    });
        }

        // Wait a bit for all requests to complete
        try {
            Thread.sleep(10000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        orchestrator.shutdown();
    }

    /**
     * Priority-based routing example
     */
    private static void priorityBasedExample() {
        System.out.println("=== Priority-Based Example ===\n");

        // Configure providers with different priorities
        ProviderConfig primaryConfig = ProviderConfig.builder("anthropic")
                .apiKey("your-anthropic-api-key")
                .maxRequestsPerMinute(100)
                .priority(1)  // Higher priority
                .build();

        ProviderConfig fallbackConfig = ProviderConfig.builder("openai")
                .apiKey("your-openai-api-key")
                .maxRequestsPerMinute(50)
                .priority(2)  // Lower priority
                .build();

        // Use priority strategy
        AIOrchestrator orchestrator = AIOrchestrator.builder()
                .addProvider(new AnthropicProvider(primaryConfig))
                .addProvider(new OpenAIProvider(fallbackConfig))
                .loadBalancingStrategy(new PriorityStrategy())
                .build();

        AIRequest request = AIRequest.builder()
                .prompt("Explain quantum computing in simple terms")
                .maxTokens(200)
                .build();

        orchestrator.sendRequest(request)
                .thenAccept(response -> {
                    System.out.println("Used provider: " + response.getProvider());
                    System.out.println("Response: " + response.getContent());
                })
                .exceptionally(error -> {
                    System.err.println("Error: " + error.getMessage());
                    return null;
                }).join();

        orchestrator.shutdown();
    }
}
