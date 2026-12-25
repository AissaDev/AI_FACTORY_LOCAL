package io.aifactorylocal.api.runtime.ollama;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/model-runtimes/ollama")
public class OllamaRuntimeController {

    private final OllamaRuntimeService runtimeService;

    public OllamaRuntimeController(OllamaRuntimeService runtimeService) {
        this.runtimeService = runtimeService;
    }

    @GetMapping("/models")
    public List<OllamaModel> listModels() {
        return runtimeService.listModels();
    }

    @GetMapping("/status")
    public OllamaRuntimeStatusResponse getStatus() {
        return runtimeService.getStatus();
    }
}
