package io.aifactorylocal.api.evaluation;

import io.aifactorylocal.api.common.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ModelEvaluationController.class)
@Import(ApiExceptionHandler.class)
class ModelEvaluationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ModelEvaluationService evaluationService;

    @Test
    void acceptsEvaluationRequestAndReturnsSummary() throws Exception {
        given(evaluationService.run(any(EvaluationRunRequest.class))).willReturn(
                new EvaluationRunResponse(
                        "qwen2.5:7b",
                        List.of(new EvaluationRunResponse.CaseResult(
                                1, "What is 2 + 2?", "4", "4", true, 1.0, 325, 12, 2
                        )),
                        new EvaluationRunResponse.Summary(1, 1, 1.0, 1.0, 325, 2)
                )
        );

        mockMvc.perform(post("/api/v1/evaluations/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "model": "qwen2.5:7b",
                                  "temperature": 0.2,
                                  "numPredict": 128,
                                  "cases": [{
                                    "prompt": "What is 2 + 2?",
                                    "referenceAnswer": "4"
                                  }]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.totalCases").value(1))
                .andExpect(jsonPath("$.summary.exactMatchRate").value(1.0))
                .andExpect(jsonPath("$.results[0].generatedAnswer").value("4"))
                .andExpect(jsonPath("$.results[0].exactMatch").value(true));
    }

    @Test
    void rejectsMoreThanFiveCasesAtTheApiBoundary() throws Exception {
        mockMvc.perform(post("/api/v1/evaluations/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "model": "qwen2.5:7b",
                                  "temperature": 0.2,
                                  "numPredict": 128,
                                  "cases": [
                                    {"prompt":"Q1","referenceAnswer":"A1"},
                                    {"prompt":"Q2","referenceAnswer":"A2"},
                                    {"prompt":"Q3","referenceAnswer":"A3"},
                                    {"prompt":"Q4","referenceAnswer":"A4"},
                                    {"prompt":"Q5","referenceAnswer":"A5"},
                                    {"prompt":"Q6","referenceAnswer":"A6"}
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Request validation failed"));
    }
}
