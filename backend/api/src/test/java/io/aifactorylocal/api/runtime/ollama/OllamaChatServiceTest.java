package io.aifactorylocal.api.runtime.ollama;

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
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OllamaChatServiceTest {

    @Test
    void sendsMessagesToLocalOllamaAndMapsGenerationMetrics() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "model": "qwen2.5:7b",
                          "stream": false,
                          "messages": [{"role":"user","content":"Hello"}],
                          "options": {"temperature":0.2}
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "model": "qwen2.5:7b",
                          "message": {"role":"assistant","content":"Hello from the local model"},
                          "done": true,
                          "total_duration": 123000000,
                          "prompt_eval_count": 12,
                          "eval_count": 8
                        }
                        """, MediaType.APPLICATION_JSON));

        OllamaChatService service = new OllamaChatService(builder.baseUrl("http://ollama.test").build());
        OllamaChatResponse response = service.chat(new OllamaChatRequest(
                "qwen2.5:7b",
                List.of(new OllamaChatMessageRequest("user", "Hello")),
                0.2,
                null
        ));

        assertThat(response.content()).isEqualTo("Hello from the local model");
        assertThat(response.durationMs()).isEqualTo(123L);
        assertThat(response.promptTokenCount()).isEqualTo(12L);
        assertThat(response.generatedTokenCount()).isEqualTo(8L);
        server.verify();
    }

    @Test
    void translatesMissingModelResponsesToRequestRejected() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        OllamaChatService service = new OllamaChatService(builder.baseUrl("http://ollama.test").build());

        assertThatThrownBy(() -> service.chat(new OllamaChatRequest(
                "missing-model", List.of(new OllamaChatMessageRequest("user", "Hello")), null, null
        ))).isInstanceOf(OllamaChatRequestRejectedException.class);
        server.verify();
    }

    @Test
    void translatesRuntimeFailuresToUnavailable() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://ollama.test/api/chat")).andRespond(withServerError());

        OllamaChatService service = new OllamaChatService(builder.baseUrl("http://ollama.test").build());

        assertThatThrownBy(() -> service.chat(new OllamaChatRequest(
                "qwen2.5:7b", List.of(new OllamaChatMessageRequest("user", "Hello")), null, null
        ))).isInstanceOf(ModelRuntimeUnavailableException.class);
        server.verify();
    }
}
