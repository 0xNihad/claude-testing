package com.ai.orchestrator.strategy;

import com.ai.orchestrator.core.AIProvider;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Round-robin load balancing strategy
 */
public class RoundRobinStrategy implements LoadBalancingStrategy {
    private final AtomicInteger counter = new AtomicInteger(0);

    @Override
    public AIProvider selectProvider(List<AIProvider> providers) {
        if (providers == null || providers.isEmpty()) {
            return null;
        }

        // Filter to only available providers
        List<AIProvider> availableProviders = providers.stream()
                .filter(AIProvider::isAvailable)
                .collect(Collectors.toList());

        if (availableProviders.isEmpty()) {
            return null;
        }

        int index = Math.abs(counter.getAndIncrement() % availableProviders.size());
        return availableProviders.get(index);
    }
}
