package io.aifactorylocal.api.runtime.ollama;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OllamaChatMessageRequest(
        @NotBlank @Pattern(regexp = "system|user|assistant") String role,
        @NotBlank @Size(max = 12000) String content
) {
}
