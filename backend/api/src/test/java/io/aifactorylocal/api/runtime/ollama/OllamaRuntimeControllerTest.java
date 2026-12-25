package io.aifactorylocal.api.runtime.ollama;

import io.aifactorylocal.api.common.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OllamaRuntimeController.class)
@Import(ApiExceptionHandler.class)
class OllamaRuntimeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OllamaRuntimeService runtimeService;

    @Test
    void returnsRuntimeStatus() throws Exception {
        given(runtimeService.getStatus()).willReturn(
                new OllamaRuntimeStatusResponse("OLLAMA", true, 2, Instant.parse("2026-01-01T10:00:00Z"))
        );

        mockMvc.perform(get("/api/v1/model-runtimes/ollama/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runtime").value("OLLAMA"))
                .andExpect(jsonPath("$.connected").value(true))
                .andExpect(jsonPath("$.modelCount").value(2));
    }

    @Test
    void reportsUnavailableRuntimeAsServiceUnavailable() throws Exception {
        given(runtimeService.getStatus()).willThrow(new ModelRuntimeUnavailableException());

        mockMvc.perform(get("/api/v1/model-runtimes/ollama/status"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Model runtime unavailable"));
    }

    @Test
    void returnsAvailableModels() throws Exception {
        given(runtimeService.listModels()).willReturn(List.of(
                new OllamaModel("qwen2.5:7b", "qwen2.5:7b",
                        Instant.parse("2026-01-01T10:00:00Z"), 4_000_000_000L, "sha256:example")
        ));

        mockMvc.perform(get("/api/v1/model-runtimes/ollama/models"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("qwen2.5:7b"))
                .andExpect(jsonPath("$[0].size").value(4_000_000_000L));
    }
}
