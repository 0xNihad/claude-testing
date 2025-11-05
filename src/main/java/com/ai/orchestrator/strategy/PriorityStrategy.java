package com.ai.orchestrator.strategy;

import com.ai.orchestrator.core.AIProvider;

import java.util.Comparator;
import java.util.List;

/**
 * Priority-based load balancing strategy
 * Selects available provider with the most rate limit remaining
 */
public class PriorityStrategy implements LoadBalancingStrategy {

    @Override
    public AIProvider selectProvider(List<AIProvider> providers) {
        if (providers == null || providers.isEmpty()) {
            return null;
        }

        return providers.stream()
                .filter(AIProvider::isAvailable)
                .filter(p -> p.getRateLimitRemaining() > 0)
                .max(Comparator.comparingInt(AIProvider::getRateLimitRemaining))
                .orElse(null);
    }
}
