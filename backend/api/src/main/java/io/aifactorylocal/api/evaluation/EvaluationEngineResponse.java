package io.aifactorylocal.api.evaluation;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

record EvaluationEngineResponse(
        String model,
        List<EvaluationEngineCaseResult> results,
        EvaluationEngineSummary summary
) {
}

record EvaluationEngineCaseResult(
        @JsonProperty("case_number") int caseNumber,
        String prompt,
        @JsonProperty("reference_answer") String referenceAnswer,
        @JsonProperty("generated_answer") String generatedAnswer,
        @JsonProperty("exact_match") boolean exactMatch,
        @JsonProperty("token_f1") double tokenF1,
        @JsonProperty("duration_ms") int durationMs,
        @JsonProperty("prompt_token_count") Integer promptTokenCount,
        @JsonProperty("generated_token_count") Integer generatedTokenCount
) {
}

record EvaluationEngineSummary(
        @JsonProperty("total_cases") int totalCases,
        @JsonProperty("exact_matches") int exactMatches,
        @JsonProperty("exact_match_rate") double exactMatchRate,
        @JsonProperty("mean_token_f1") double meanTokenF1,
        @JsonProperty("average_latency_ms") int averageLatencyMs,
        @JsonProperty("total_generated_tokens") int totalGeneratedTokens
) {
}
