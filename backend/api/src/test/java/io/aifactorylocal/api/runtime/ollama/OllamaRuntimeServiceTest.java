package io.aifactorylocal.api.runtime.ollama;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OllamaRuntimeServiceTest {

    @Test
    void discoversModelsFromOllamaTagsEndpoint() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://ollama.test/api/tags"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "models": [{
                            "name": "qwen2.5:7b",
                            "model": "qwen2.5:7b",
                            "modified_at": "2026-01-01T10:00:00Z",
                            "size": 4096,
                            "digest": "sha256:abc"
                          }]
                        }
                        """, MediaType.APPLICATION_JSON));

        OllamaRuntimeService service = new OllamaRuntimeService(
                builder.baseUrl("http://ollama.test").build()
        );

        assertThat(service.listModels())
                .hasSize(1)
                .first()
                .extracting(OllamaModel::name)
                .isEqualTo("qwen2.5:7b");
        server.verify();
    }

    @Test
    void translatesRemoteServerFailureIntoRuntimeUnavailableException() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://ollama.test/api/tags"))
                .andRespond(withServerError());

        OllamaRuntimeService service = new OllamaRuntimeService(
                builder.baseUrl("http://ollama.test").build()
        );

        assertThatThrownBy(service::listModels)
                .isInstanceOf(ModelRuntimeUnavailableException.class);
        server.verify();
    }
}
