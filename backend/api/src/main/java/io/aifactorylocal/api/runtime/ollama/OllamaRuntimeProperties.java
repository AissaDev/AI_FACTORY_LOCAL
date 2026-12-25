package io.aifactorylocal.api.runtime.ollama;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ai.ollama")
public record OllamaRuntimeProperties(String baseUrl) {
}
