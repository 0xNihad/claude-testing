package com.ai.orchestrator.providers;

import com.ai.orchestrator.config.ProviderConfig;
import com.ai.orchestrator.core.BaseAIProvider;
import com.ai.orchestrator.model.AIRequest;
import com.ai.orchestrator.model.AIResponse;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import okhttp3.*;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

/**
 * Anthropic (Claude) AI provider implementation
 */
public class AnthropicProvider extends BaseAIProvider {
    private static final String DEFAULT_BASE_URL = "https://api.anthropic.com/v1";
    private static final String MESSAGES_ENDPOINT = "/messages";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final Gson gson = new Gson();

    public AnthropicProvider(ProviderConfig config) {
        super(config);
    }

    @Override
    public CompletableFuture<AIResponse> sendRequest(AIRequest request) {
        if (!acquireRateLimit()) {
            return CompletableFuture.failedFuture(
                    new RuntimeException("Rate limit exceeded for Anthropic")
            );
        }

        return CompletableFuture.supplyAsync(() -> {
            long startTime = System.currentTimeMillis();

            try {
                String requestBody = buildRequestBody(request);
                Request httpRequest = buildHttpRequest(requestBody);

                try (Response response = httpClient.newCall(httpRequest).execute()) {
                    if (!response.isSuccessful()) {
                        throw new IOException("Unexpected response code: " + response.code() +
                                " - " + response.body().string());
                    }

                    String responseBody = response.body().string();
                    return parseResponse(responseBody, startTime);
                }
            } catch (Exception e) {
                logger.error("Error calling Anthropic API: {}", e.getMessage(), e);
                throw new RuntimeException("Anthropic API call failed", e);
            }
        });
    }

    private String buildRequestBody(AIRequest request) {
        JsonObject body = new JsonObject();

        // Set model (default to claude-3-5-sonnet if not specified)
        String model = request.getModel();
        if (model == null || model.equals("default")) {
            model = "claude-3-5-sonnet-20241022";
        }
        body.addProperty("model", model);

        // Add messages
        JsonObject message = new JsonObject();
        message.addProperty("role", "user");
        message.addProperty("content", request.getPrompt());

        com.google.gson.JsonArray messages = new com.google.gson.JsonArray();
        messages.add(message);
        body.add("messages", messages);

        // Add parameters
        body.addProperty("max_tokens", request.getMaxTokens());
        body.addProperty("temperature", request.getTemperature());

        return gson.toJson(body);
    }

    private Request buildHttpRequest(String requestBody) {
        String baseUrl = config.getBaseUrl() != null ? config.getBaseUrl() : DEFAULT_BASE_URL;
        String url = baseUrl + MESSAGES_ENDPOINT;

        Request.Builder builder = new Request.Builder()
                .url(url)
                .post(RequestBody.create(requestBody, JSON))
                .header("x-api-key", config.getApiKey())
                .header("anthropic-version", "2023-06-01")
                .header("content-type", "application/json");

        // Add any additional headers from config
        config.getAdditionalHeaders().forEach(builder::header);

        return builder.build();
    }

    private AIResponse parseResponse(String responseBody, long startTime) {
        JsonObject json = gson.fromJson(responseBody, JsonObject.class);

        String content = json.getAsJsonArray("content")
                .get(0)
                .getAsJsonObject()
                .get("text")
                .getAsString();

        int tokensUsed = 0;
        if (json.has("usage")) {
            JsonObject usage = json.getAsJsonObject("usage");
            tokensUsed = usage.get("input_tokens").getAsInt() +
                        usage.get("output_tokens").getAsInt();
        }

        long responseTime = System.currentTimeMillis() - startTime;

        return AIResponse.builder()
                .content(content)
                .provider("anthropic")
                .model(json.get("model").getAsString())
                .tokensUsed(tokensUsed)
                .responseTimeMs(responseTime)
                .build();
    }

    @Override
    public String getProviderName() {
        return "anthropic";
    }
}
