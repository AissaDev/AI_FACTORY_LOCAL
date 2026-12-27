package io.aifactorylocal.api.evaluation;

import java.util.List;

public record EvaluationRunResponse(
        String model,
        List<CaseResult> results,
        Summary summary
) {
    public record CaseResult(
            int caseNumber,
            String prompt,
            String referenceAnswer,
            String generatedAnswer,
            boolean exactMatch,
            double tokenF1,
            int durationMs,
            Integer promptTokenCount,
            Integer generatedTokenCount
    ) {
    }

    public record Summary(
            int totalCases,
            int exactMatches,
            double exactMatchRate,
            double meanTokenF1,
            int averageLatencyMs,
            int totalGeneratedTokens
    ) {
    }
}
