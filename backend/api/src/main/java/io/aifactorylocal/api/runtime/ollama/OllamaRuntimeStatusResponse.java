package io.aifactorylocal.api.runtime.ollama;

import java.time.Instant;

public record OllamaRuntimeStatusResponse(
        String runtime,
        boolean connected,
        int modelCount,
        Instant checkedAt
) {
}
