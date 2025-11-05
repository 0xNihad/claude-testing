# AI Orchestrator

A robust Java-based AI orchestrator that manages API calls across multiple AI providers (Anthropic Claude, OpenAI, and local models) with advanced features like rate limiting, automatic retries with exponential backoff, and intelligent load balancing.

## Features

- **Multi-Provider Support**: Seamlessly work with Anthropic (Claude), OpenAI, and local models (Ollama, LM Studio)
- **Intelligent Load Balancing**: Choose from multiple strategies:
  - Round-robin distribution
  - Priority-based routing
  - Custom strategies
- **Rate Limiting**: Built-in rate limiting using Guava's RateLimiter
- **Automatic Retry Logic**: Exponential backoff for failed requests
- **Async Architecture**: Non-blocking CompletableFuture-based API
- **Configurable**: Flexible configuration for each provider
- **Extensible**: Easy to add new providers and load balancing strategies

## Requirements

- Java 17 or higher
- Maven 3.6+

## Installation

### Using Maven

Add this to your `pom.xml`:

```xml
<dependency>
    <groupId>com.ai</groupId>
    <artifactId>ai-orchestrator</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Build from Source

```bash
git clone <repository-url>
cd ai-orchestrator
mvn clean install
```

## Quick Start

### Single Provider Example

```java
import com.ai.orchestrator.config.ProviderConfig;
import com.ai.orchestrator.core.AIOrchestrator;
import com.ai.orchestrator.model.AIRequest;
import com.ai.orchestrator.providers.AnthropicProvider;

// Configure provider
ProviderConfig config = ProviderConfig.builder("anthropic")
    .apiKey("your-api-key")
    .maxRequestsPerMinute(50)
    .build();

// Create orchestrator
AIOrchestrator orchestrator = AIOrchestrator.builder()
    .addProvider(new AnthropicProvider(config))
    .build();

// Send request
AIRequest request = AIRequest.builder()
    .prompt("What is the capital of France?")
    .maxTokens(100)
    .build();

orchestrator.sendRequest(request)
    .thenAccept(response -> {
        System.out.println("Response: " + response.getContent());
        System.out.println("Tokens: " + response.getTokensUsed());
    });

orchestrator.shutdown();
```

### Multi-Provider with Load Balancing

```java
import com.ai.orchestrator.strategy.RoundRobinStrategy;

// Configure multiple providers
ProviderConfig anthropicConfig = ProviderConfig.builder("anthropic")
    .apiKey("anthropic-key")
    .maxRequestsPerMinute(50)
    .build();

ProviderConfig openaiConfig = ProviderConfig.builder("openai")
    .apiKey("openai-key")
    .maxRequestsPerMinute(60)
    .build();

ProviderConfig localConfig = ProviderConfig.builder("local")
    .baseUrl("http://localhost:11434")
    .maxRequestsPerMinute(100)
    .build();

// Create orchestrator with round-robin load balancing
AIOrchestrator orchestrator = AIOrchestrator.builder()
    .addProvider(new AnthropicProvider(anthropicConfig))
    .addProvider(new OpenAIProvider(openaiConfig))
    .addProvider(new LocalModelProvider(localConfig))
    .loadBalancingStrategy(new RoundRobinStrategy())
    .maxRetries(3)
    .retryDelayMs(1000)
    .build();
```

## Configuration

### Provider Configuration Options

```java
ProviderConfig config = ProviderConfig.builder("provider-name")
    .apiKey("your-api-key")              // API key (not required for local)
    .baseUrl("https://api.example.com")  // Custom base URL
    .maxRequestsPerMinute(60)            // Rate limit (requests/min)
    .maxRetries(3)                       // Max retry attempts
    .retryDelayMs(1000)                  // Initial retry delay
    .timeoutSeconds(60)                  // Request timeout
    .addHeader("Custom-Header", "value") // Additional headers
    .priority(1)                         // Priority for routing
    .build();
```

### Orchestrator Configuration

```java
AIOrchestrator orchestrator = AIOrchestrator.builder()
    .addProvider(provider)                      // Add providers
    .loadBalancingStrategy(new RoundRobinStrategy())  // Load balancing
    .maxRetries(3)                              // Max retry attempts
    .retryDelayMs(1000)                         // Base retry delay
    .build();
```

## Supported Providers

### Anthropic (Claude)

```java
ProviderConfig config = ProviderConfig.builder("anthropic")
    .apiKey("sk-ant-...")
    .build();

AIProvider provider = new AnthropicProvider(config);
```

Default model: `claude-3-5-sonnet-20241022`

### OpenAI

```java
ProviderConfig config = ProviderConfig.builder("openai")
    .apiKey("sk-...")
    .build();

AIProvider provider = new OpenAIProvider(config);
```

Default model: `gpt-4`

### Local Models (Ollama)

```java
ProviderConfig config = ProviderConfig.builder("local")
    .baseUrl("http://localhost:11434")
    .build();

AIProvider provider = new LocalModelProvider(config);
```

Default model: `llama2`

## Load Balancing Strategies

### Round-Robin

Distributes requests evenly across all available providers:

```java
.loadBalancingStrategy(new RoundRobinStrategy())
```

### Priority-Based

Selects the provider with the most available rate limit:

```java
.loadBalancingStrategy(new PriorityStrategy())
```

### Custom Strategy

Implement the `LoadBalancingStrategy` interface:

```java
public class CustomStrategy implements LoadBalancingStrategy {
    @Override
    public AIProvider selectProvider(List<AIProvider> providers) {
        // Your custom logic here
        return selectedProvider;
    }
}
```

## Request Options

```java
AIRequest request = AIRequest.builder()
    .prompt("Your prompt here")
    .model("claude-3-5-sonnet-20241022")  // Optional, provider default used
    .maxTokens(1024)                       // Default: 1024
    .temperature(0.7)                      // Default: 0.7
    .addParam("key", value)                // Provider-specific params
    .build();
```

## Error Handling

The orchestrator automatically handles:

- **Rate Limiting**: Requests wait for rate limit availability
- **Retries**: Failed requests are retried with exponential backoff
- **Provider Failures**: Automatically tries another provider if available

```java
orchestrator.sendRequest(request)
    .thenAccept(response -> {
        // Success
    })
    .exceptionally(error -> {
        System.err.println("All retries failed: " + error.getMessage());
        return null;
    });
```

## Architecture

```
AIOrchestrator
    ├── LoadBalancingStrategy
    │   ├── RoundRobinStrategy
    │   └── PriorityStrategy
    │
    └── AIProvider (interface)
        ├── BaseAIProvider
        │   ├── AnthropicProvider
        │   ├── OpenAIProvider
        │   └── LocalModelProvider
        │
        └── Rate Limiting (Guava RateLimiter)
```

## Advanced Usage

### Dynamic Provider Management

```java
// Add provider at runtime
AIProvider newProvider = new OpenAIProvider(config);
orchestrator.addProvider(newProvider);

// Remove provider
orchestrator.removeProvider("openai");

// Get all providers
List<AIProvider> providers = orchestrator.getProviders();
```

### Monitoring

```java
AIResponse response = orchestrator.sendRequest(request).join();

System.out.println("Provider: " + response.getProvider());
System.out.println("Model: " + response.getModel());
System.out.println("Tokens: " + response.getTokensUsed());
System.out.println("Response Time: " + response.getResponseTimeMs() + "ms");
```

## Dependencies

- OkHttp 4.12.0 - HTTP client
- Gson 2.10.1 - JSON processing
- Guava 32.1.3 - Rate limiting
- SLF4J 2.0.9 - Logging
- JUnit 5.10.1 - Testing

## Best Practices

1. **API Keys**: Use environment variables or secure vaults for API keys
2. **Rate Limits**: Configure based on your API plan limits
3. **Timeouts**: Set appropriate timeouts for your use case
4. **Shutdown**: Always call `orchestrator.shutdown()` to clean up resources
5. **Error Handling**: Always handle exceptions in CompletableFuture chains

## Examples

See the `Example.java` file for complete working examples:

```bash
mvn compile
mvn exec:java -Dexec.mainClass="com.ai.orchestrator.Example"
```

## Testing

```bash
mvn test
```

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests
5. Submit a pull request

## License

MIT License

## Support

For issues and questions, please open an issue on GitHub.

## Roadmap

- [ ] Circuit breaker pattern
- [ ] Metrics and monitoring dashboard
- [ ] Streaming responses support
- [ ] Additional providers (Cohere, Hugging Face, etc.)
- [ ] Request queuing and prioritization
- [ ] Cost optimization strategies
- [ ] Caching layer
