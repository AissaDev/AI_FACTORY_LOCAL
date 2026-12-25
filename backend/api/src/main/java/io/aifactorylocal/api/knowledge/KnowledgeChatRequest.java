package io.aifactorylocal.api.knowledge;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record KnowledgeChatRequest(
        @NotBlank @Size(max = 2000) String query,
        @JsonProperty("embedding_model") @JsonAlias("embeddingModel")
        @NotBlank @Size(max = 120) String embeddingModel,
        @JsonProperty("generation_model") @JsonAlias("generationModel")
        @NotBlank @Size(max = 120) String generationModel,
        @JsonProperty("top_k") @JsonAlias("topK")
        @NotNull @Min(1) @Max(8) Integer topK,
        @DecimalMin("0.0") @DecimalMax("2.0") Double temperature
) {
}
