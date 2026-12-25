package io.aifactorylocal.api.system;

import io.aifactorylocal.domain.PlatformIdentity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/system")
public class SystemHealthController {

    private static final PlatformIdentity IDENTITY =
            new PlatformIdentity("ai-factory-local-api", "0.1.0-SNAPSHOT");

    @GetMapping("/health")
    public SystemHealthResponse health() {
        return new SystemHealthResponse(
                "UP",
                IDENTITY.name(),
                IDENTITY.version(),
                Instant.now()
        );
    }
}
