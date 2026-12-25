package io.aifactorylocal.api.evaluation;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ModelEvaluationServiceTest {

    @Test
    void forwardsEvaluationAndMapsMetricsAndCaseResults() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://engine.test/api/v1/evaluations/run"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "model": "qwen2.5:7b",
                          "temperature": 0.2,
                          "num_predict": 128,
                          "cases": [{
                            "prompt": "What is 2 + 2?",
                            "reference_answer": "4"
                          }]
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "model": "qwen2.5:7b",
                          "results": [{
                            "case_number": 1,
                            "prompt": "What is 2 + 2?",
                            "reference_answer": "4",
                            "generated_answer": "4",
                            "exact_match": true,
                            "token_f1": 1.0,
                            "duration_ms": 325,
                            "prompt_token_count": 12,
                            "generated_token_count": 2
                          }],
                          "summary": {
                            "total_cases": 1,
                            "exact_matches": 1,
                            "exact_match_rate": 1.0,
                            "mean_token_f1": 1.0,
                            "average_latency_ms": 325,
                            "total_generated_tokens": 2
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        ModelEvaluationService service = new ModelEvaluationService(
                builder.baseUrl("http://engine.test").build()
        );
        EvaluationRunRequest request = new EvaluationRunRequest(
                "qwen2.5:7b",
                List.of(new EvaluationRunRequest.CaseInput("What is 2 + 2?", "4")),
                0.2,
                128
        );

        EvaluationRunResponse response = service.run(request);

        assertThat(response.model()).isEqualTo("qwen2.5:7b");
        assertThat(response.summary().exactMatchRate()).isEqualTo(1.0);
        assertThat(response.summary().averageLatencyMs()).isEqualTo(325);
        assertThat(response.results()).hasSize(1);
        assertThat(response.results().getFirst().generatedAnswer()).isEqualTo("4");
        assertThat(response.results().getFirst().exactMatch()).isTrue();
        server.verify();
    }

    @Test
    void mapsMissingModelErrorsToRequestRejected() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://engine.test/api/v1/evaluations/run"))
                .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY));

        ModelEvaluationService service = new ModelEvaluationService(
                builder.baseUrl("http://engine.test").build()
        );

        assertThatThrownBy(() -> service.run(new EvaluationRunRequest(
                "missing-model",
                List.of(new EvaluationRunRequest.CaseInput("Question?", "Answer")),
                0.2,
                128
        ))).isInstanceOf(EvaluationRequestRejectedException.class);
        server.verify();
    }
}
