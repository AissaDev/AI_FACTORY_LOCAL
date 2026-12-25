package io.aifactorylocal.api.runtime.ollama;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class OllamaChatService {

    private final RestClient ollamaInferenceRestClient;

    public OllamaChatService(@Qualifier("ollamaInferenceRestClient") RestClient ollamaInferenceRestClient) {
        this.ollamaInferenceRestClient = ollamaInferenceRestClient;
    }

    public OllamaChatResponse chat(OllamaChatRequest request) {
        List<Map<String, String>> messages = request.messages().stream()
                .map(message -> Map.of("role", message.role(), "content", message.content()))
                .toList();

        Map<String, Object> body = new HashMap<>();
        body.put("model", request.model().trim());
        body.put("messages", messages);
        body.put("stream", false);

        Map<String, Object> options = new HashMap<>();
        if (request.temperature() != null) {
            options.put("temperature", request.temperature());
        }
        if (request.numPredict() != null) {
            options.put("num_predict", request.numPredict());
        }
        if (!options.isEmpty()) {
            body.put("options", options);
        }

        try {
            OllamaChatCompletion completion = ollamaInferenceRestClient.post()
                    .uri("/api/chat")
                    .body(body)
                    .retrieve()
                    .body(OllamaChatCompletion.class);

            if (completion == null || completion.message() == null) {
                throw new ModelRuntimeUnavailableException();
            }

            return new OllamaChatResponse(
                    completion.model(),
                    completion.message().content(),
                    completion.done(),
                    toMilliseconds(completion.totalDurationNanos()),
                    completion.promptTokenCount(),
                    completion.generatedTokenCount()
            );
        } catch (HttpClientErrorException exception) {
            throw new OllamaChatRequestRejectedException();
        } catch (RestClientException exception) {
            throw new ModelRuntimeUnavailableException();
        }
    }

    private Long toMilliseconds(Long nanoseconds) {
        return nanoseconds == null ? null : nanoseconds / 1_000_000L;
    }

    private record OllamaChatCompletion(
            String model,
            OllamaChatMessage message,
            boolean done,
            @JsonProperty("total_duration") Long totalDurationNanos,
            @JsonProperty("prompt_eval_count") Long promptTokenCount,
            @JsonProperty("eval_count") Long generatedTokenCount
    ) {
    }

    private record OllamaChatMessage(String role, String content) {
    }
}
