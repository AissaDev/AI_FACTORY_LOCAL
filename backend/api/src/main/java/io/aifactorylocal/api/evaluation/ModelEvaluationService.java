package io.aifactorylocal.api.evaluation;

import io.aifactorylocal.api.data.AiEngineUnavailableException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Service
public class ModelEvaluationService {

    private final RestClient aiEngineRestClient;

    public ModelEvaluationService(@Qualifier("aiEngineEvaluationRestClient") RestClient aiEngineRestClient) {
        this.aiEngineRestClient = aiEngineRestClient;
    }

    public EvaluationRunResponse run(EvaluationRunRequest request) {
        try {
            EvaluationEngineResponse response = aiEngineRestClient.post()
                    .uri("/api/v1/evaluations/run")
                    .body(request)
                    .retrieve()
                    .body(EvaluationEngineResponse.class);

            if (response == null || response.summary() == null) {
                throw new AiEngineUnavailableException();
            }

            List<EvaluationRunResponse.CaseResult> results = response.results() == null
                    ? List.of()
                    : response.results().stream()
                            .map(result -> new EvaluationRunResponse.CaseResult(
                                    result.caseNumber(),
                                    result.prompt(),
                                    result.referenceAnswer(),
                                    result.generatedAnswer(),
                                    result.exactMatch(),
                                    result.tokenF1(),
                                    result.durationMs(),
                                    result.promptTokenCount(),
                                    result.generatedTokenCount()
                            ))
                            .toList();

            EvaluationRunResponse.Summary summary = new EvaluationRunResponse.Summary(
                    response.summary().totalCases(),
                    response.summary().exactMatches(),
                    response.summary().exactMatchRate(),
                    response.summary().meanTokenF1(),
                    response.summary().averageLatencyMs(),
                    response.summary().totalGeneratedTokens()
            );

            return new EvaluationRunResponse(response.model(), results, summary);
        } catch (HttpClientErrorException exception) {
            throw new EvaluationRequestRejectedException(
                    "The local evaluation request was rejected. Check the selected model and test cases."
            );
        } catch (RestClientException exception) {
            throw new AiEngineUnavailableException();
        }
    }
}
