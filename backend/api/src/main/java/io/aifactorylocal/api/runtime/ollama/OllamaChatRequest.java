package io.aifactorylocal.api.runtime.ollama;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record OllamaChatRequest(
        @NotBlank @Size(max = 120) String model,
        @NotEmpty @Size(max = 40) List<@Valid OllamaChatMessageRequest> messages,
        @DecimalMin("0.0") @DecimalMax("2.0") Double temperature,
        @Min(1) @Max(8192) Integer numPredict
) {
}
