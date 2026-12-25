package io.aifactorylocal.api.runtime.ollama;

import io.aifactorylocal.api.common.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OllamaChatController.class)
@Import(ApiExceptionHandler.class)
class OllamaChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OllamaChatService chatService;

    @Test
    void acceptsChatRequestAndReturnsAssistantMessage() throws Exception {
        given(chatService.chat(any(OllamaChatRequest.class))).willReturn(
                new OllamaChatResponse("qwen2.5:7b", "Hello from Ollama", true, 250L, 10L, 8L)
        );

        mockMvc.perform(post("/api/v1/model-runtimes/ollama/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "model": "qwen2.5:7b",
                                  "messages": [{"role":"user","content":"Hello"}],
                                  "temperature": 0.2
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Hello from Ollama"))
                .andExpect(jsonPath("$.durationMs").value(250))
                .andExpect(jsonPath("$.generatedTokenCount").value(8));
    }

    @Test
    void rejectsEmptyMessages() throws Exception {
        mockMvc.perform(post("/api/v1/model-runtimes/ollama/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"model":"qwen2.5:7b","messages":[]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Request validation failed"));
    }

    @Test
    void mapsMissingModelToUnprocessableEntity() throws Exception {
        given(chatService.chat(any(OllamaChatRequest.class)))
                .willThrow(new OllamaChatRequestRejectedException());

        mockMvc.perform(post("/api/v1/model-runtimes/ollama/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"model":"missing-model","messages":[{"role":"user","content":"Hello"}]}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Ollama rejected the chat request"));
    }
}
