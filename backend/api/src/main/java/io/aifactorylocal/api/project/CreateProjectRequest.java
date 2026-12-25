package io.aifactorylocal.api.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProjectRequest(
        @NotBlank(message = "Project name is required")
        @Size(max = 120, message = "Project name must contain at most 120 characters")
        String name,

        @Size(max = 1000, message = "Description must contain at most 1000 characters")
        String description
) {
}
