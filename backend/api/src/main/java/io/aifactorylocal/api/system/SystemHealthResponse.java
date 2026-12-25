package io.aifactorylocal.api.system;

import java.time.Instant;

public record SystemHealthResponse(
        String status,
        String service,
        String version,
        Instant timestamp
) {
}
