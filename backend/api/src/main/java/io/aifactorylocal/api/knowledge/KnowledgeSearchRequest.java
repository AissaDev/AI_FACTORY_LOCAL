package io.aifactorylocal.api.knowledge;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record KnowledgeSearchRequest(
        @NotBlank @Size(max = 2000) String query,
        @JsonProperty("embedding_model") @JsonAlias("embeddingModel")
        @NotBlank @Size(max = 120) String embeddingModel,
        @JsonProperty("top_k") @JsonAlias("topK")
        @NotNull @Min(1) @Max(10) Integer topK
) {
}
