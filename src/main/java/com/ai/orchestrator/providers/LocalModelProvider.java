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
 * Local model provider (Ollama, LM Studio, etc.)
 */
public class LocalModelProvider extends BaseAIProvider {
    private static final String DEFAULT_BASE_URL = "http://localhost:11434";
    private static final String GENERATE_ENDPOINT = "/api/generate";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final Gson gson = new Gson();

    public LocalModelProvider(ProviderConfig config) {
        super(config);
    }

    @Override
    public CompletableFuture<AIResponse> sendRequest(AIRequest request) {
        if (!acquireRateLimit()) {
            return CompletableFuture.failedFuture(
                    new RuntimeException("Rate limit exceeded for Local Model")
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
                                " - " + (response.body() != null ? response.body().string() : "No body"));
                    }

                    String responseBody = response.body().string();
                    return parseResponse(responseBody, request.getModel(), startTime);
                }
            } catch (Exception e) {
                logger.error("Error calling Local Model API: {}", e.getMessage(), e);
                throw new RuntimeException("Local Model API call failed", e);
            }
        });
    }

    private String buildRequestBody(AIRequest request) {
        JsonObject body = new JsonObject();

        // Set model (default to llama2 if not specified)
        String model = request.getModel();
        if (model == null || model.equals("default")) {
            model = "llama2";
        }
        body.addProperty("model", model);
        body.addProperty("prompt", request.getPrompt());
        body.addProperty("stream", false);

        // Add options
        JsonObject options = new JsonObject();
        options.addProperty("temperature", request.getTemperature());
        options.addProperty("num_predict", request.getMaxTokens());
        body.add("options", options);

        return gson.toJson(body);
    }

    private Request buildHttpRequest(String requestBody) {
        String baseUrl = config.getBaseUrl() != null ? config.getBaseUrl() : DEFAULT_BASE_URL;
        String url = baseUrl + GENERATE_ENDPOINT;

        Request.Builder builder = new Request.Builder()
                .url(url)
                .post(RequestBody.create(requestBody, JSON))
                .header("Content-Type", "application/json");

        // Add any additional headers from config
        config.getAdditionalHeaders().forEach(builder::header);

        return builder.build();
    }

    private AIResponse parseResponse(String responseBody, String modelName, long startTime) {
        JsonObject json = gson.fromJson(responseBody, JsonObject.class);

        String content = json.get("response").getAsString();

        // Local models may not always provide token counts
        int tokensUsed = 0;
        if (json.has("eval_count")) {
            tokensUsed = json.get("eval_count").getAsInt();
        }

        long responseTime = System.currentTimeMillis() - startTime;

        return AIResponse.builder()
                .content(content)
                .provider("local")
                .model(modelName)
                .tokensUsed(tokensUsed)
                .responseTimeMs(responseTime)
                .build();
    }

    @Override
    public String getProviderName() {
        return "local";
    }

    @Override
    public boolean isAvailable() {
        // For local models, check if the service is reachable
        try {
            String baseUrl = config.getBaseUrl() != null ? config.getBaseUrl() : DEFAULT_BASE_URL;
            Request request = new Request.Builder()
                    .url(baseUrl)
                    .head()
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                return response.isSuccessful();
            }
        } catch (Exception e) {
            logger.debug("Local model service not available: {}", e.getMessage());
            return false;
        }
    }
}
