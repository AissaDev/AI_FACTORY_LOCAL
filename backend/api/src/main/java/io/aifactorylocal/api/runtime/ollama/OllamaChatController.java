package io.aifactorylocal.api.runtime.ollama;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/model-runtimes/ollama")
public class OllamaChatController {

    private final OllamaChatService chatService;

    public OllamaChatController(OllamaChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/chat")
    public OllamaChatResponse chat(@Valid @RequestBody OllamaChatRequest request) {
        return chatService.chat(request);
    }
}
