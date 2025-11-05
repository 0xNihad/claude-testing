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
 * OpenAI provider implementation
 */
public class OpenAIProvider extends BaseAIProvider {
    private static final String DEFAULT_BASE_URL = "https://api.openai.com/v1";
    private static final String CHAT_COMPLETIONS_ENDPOINT = "/chat/completions";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final Gson gson = new Gson();

    public OpenAIProvider(ProviderConfig config) {
        super(config);
    }

    @Override
    public CompletableFuture<AIResponse> sendRequest(AIRequest request) {
        if (!acquireRateLimit()) {
            return CompletableFuture.failedFuture(
                    new RuntimeException("Rate limit exceeded for OpenAI")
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
                logger.error("Error calling OpenAI API: {}", e.getMessage(), e);
                throw new RuntimeException("OpenAI API call failed", e);
            }
        });
    }

    private String buildRequestBody(AIRequest request) {
        JsonObject body = new JsonObject();

        // Set model (default to gpt-4 if not specified)
        String model = request.getModel();
        if (model == null || model.equals("default")) {
            model = "gpt-4";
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
        String url = baseUrl + CHAT_COMPLETIONS_ENDPOINT;

        Request.Builder builder = new Request.Builder()
                .url(url)
                .post(RequestBody.create(requestBody, JSON))
                .header("Authorization", "Bearer " + config.getApiKey())
                .header("Content-Type", "application/json");

        // Add any additional headers from config
        config.getAdditionalHeaders().forEach(builder::header);

        return builder.build();
    }

    private AIResponse parseResponse(String responseBody, long startTime) {
        JsonObject json = gson.fromJson(responseBody, JsonObject.class);

        String content = json.getAsJsonArray("choices")
                .get(0)
                .getAsJsonObject()
                .getAsJsonObject("message")
                .get("content")
                .getAsString();

        int tokensUsed = 0;
        if (json.has("usage")) {
            JsonObject usage = json.getAsJsonObject("usage");
            tokensUsed = usage.get("total_tokens").getAsInt();
        }

        long responseTime = System.currentTimeMillis() - startTime;

        return AIResponse.builder()
                .content(content)
                .provider("openai")
                .model(json.get("model").getAsString())
                .tokensUsed(tokensUsed)
                .responseTimeMs(responseTime)
                .build();
    }

    @Override
    public String getProviderName() {
        return "openai";
    }
}
