package com.ai.orchestrator.strategy;

import com.ai.orchestrator.core.AIProvider;

import java.util.List;

/**
 * Strategy for selecting which provider to use for a request
 */
public interface LoadBalancingStrategy {

    /**
     * Select a provider from the available list
     * @param providers List of available providers
     * @return Selected provider, or null if none available
     */
    AIProvider selectProvider(List<AIProvider> providers);
}
