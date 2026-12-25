package io.aifactorylocal.api.runtime.ollama;

public record OllamaChatResponse(
        String model,
        String content,
        boolean done,
        Long durationMs,
        Long promptTokenCount,
        Long generatedTokenCount
) {
}
