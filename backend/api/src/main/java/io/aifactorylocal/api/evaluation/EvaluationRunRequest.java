package io.aifactorylocal.api.evaluation;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record EvaluationRunRequest(
        @NotBlank @Size(max = 120) String model,
        @NotEmpty @Size(max = 5) List<@Valid CaseInput> cases,
        @NotNull @DecimalMin("0.0") @DecimalMax("2.0") Double temperature,
        @JsonProperty("num_predict") @JsonAlias("numPredict")
        @NotNull @Min(1) @Max(512) Integer numPredict
) {
    public record CaseInput(
            @NotBlank @Size(max = 4000) String prompt,
            @JsonProperty("reference_answer") @JsonAlias("referenceAnswer")
            @NotBlank @Size(max = 4000) String referenceAnswer
    ) {
    }
}
