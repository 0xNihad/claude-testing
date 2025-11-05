package com.ai.orchestrator.core;

import com.ai.orchestrator.config.ProviderConfig;
import com.google.common.util.concurrent.RateLimiter;
import okhttp3.OkHttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Base class for AI providers with rate limiting support
 */
public abstract class BaseAIProvider implements AIProvider {
    protected static final Logger logger = LoggerFactory.getLogger(BaseAIProvider.class);

    protected final ProviderConfig config;
    protected final OkHttpClient httpClient;
    protected final RateLimiter rateLimiter;
    protected final AtomicInteger rateLimitRemaining;

    protected BaseAIProvider(ProviderConfig config) {
        this.config = config;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(config.getTimeoutSeconds(), TimeUnit.SECONDS)
                .readTimeout(config.getTimeoutSeconds(), TimeUnit.SECONDS)
                .writeTimeout(config.getTimeoutSeconds(), TimeUnit.SECONDS)
                .build();

        // Create rate limiter based on max requests per minute
        double permitsPerSecond = config.getMaxRequestsPerMinute() / 60.0;
        this.rateLimiter = RateLimiter.create(permitsPerSecond);
        this.rateLimitRemaining = new AtomicInteger(config.getMaxRequestsPerMinute());
    }

    /**
     * Acquire a permit from the rate limiter before making a request
     */
    protected boolean acquireRateLimit() {
        boolean acquired = rateLimiter.tryAcquire();
        if (acquired) {
            int remaining = rateLimitRemaining.decrementAndGet();
            if (remaining < 0) {
                rateLimitRemaining.set(0);
            }
            logger.debug("Rate limit acquired for {}. Remaining: {}", getProviderName(), remaining);
        } else {
            logger.warn("Rate limit exceeded for {}", getProviderName());
        }
        return acquired;
    }

    @Override
    public int getRateLimitRemaining() {
        return Math.max(0, rateLimitRemaining.get());
    }

    @Override
    public boolean isAvailable() {
        return getRateLimitRemaining() > 0;
    }

    @Override
    public void close() {
        logger.info("Closing provider: {}", getProviderName());
        httpClient.dispatcher().executorService().shutdown();
        httpClient.connectionPool().evictAll();
    }
}
