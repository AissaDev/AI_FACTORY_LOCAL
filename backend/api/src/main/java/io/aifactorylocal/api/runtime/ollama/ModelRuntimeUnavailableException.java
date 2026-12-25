package io.aifactorylocal.api.runtime.ollama;

public class ModelRuntimeUnavailableException extends RuntimeException {
    public ModelRuntimeUnavailableException() {
        super("The configured Ollama runtime is unavailable. Check that Ollama is running and reachable.");
    }
}
