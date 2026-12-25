package io.aifactorylocal.api.data;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ai.engine")
public record AiEngineProperties(String baseUrl) {
}
