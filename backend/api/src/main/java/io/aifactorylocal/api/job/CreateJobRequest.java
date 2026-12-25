package io.aifactorylocal.api.job;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateJobRequest(
        @NotNull UUID projectId,
        @NotNull JobType type,
        @NotBlank @Size(max = 120) String name,
        @Size(max = 2000) String description
) {
}
