package io.aifactorylocal.api.runtime.ollama;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record OllamaModel(
        String name,
        String model,
        @JsonProperty("modified_at") Instant modifiedAt,
        Long size,
        String digest
) {
}
