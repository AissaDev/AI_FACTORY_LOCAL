package io.aifactorylocal.api.runtime.ollama;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;

@Service
public class OllamaRuntimeService {

    private final RestClient ollamaRestClient;

    public OllamaRuntimeService(RestClient ollamaRestClient) {
        this.ollamaRestClient = ollamaRestClient;
    }

    public List<OllamaModel> listModels() {
        try {
            OllamaTagsResponse response = ollamaRestClient.get()
                    .uri("/api/tags")
                    .retrieve()
                    .body(OllamaTagsResponse.class);
            return response == null || response.models() == null
                    ? List.of()
                    : List.copyOf(response.models());
        } catch (RestClientException exception) {
            throw new ModelRuntimeUnavailableException();
        }
    }

    public OllamaRuntimeStatusResponse getStatus() {
        List<OllamaModel> models = listModels();
        return new OllamaRuntimeStatusResponse(
                "OLLAMA",
                true,
                models.size(),
                Instant.now()
        );
    }
}
