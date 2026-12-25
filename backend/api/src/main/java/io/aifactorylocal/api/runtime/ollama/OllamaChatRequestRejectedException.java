package io.aifactorylocal.api.runtime.ollama;

public class OllamaChatRequestRejectedException extends RuntimeException {
    public OllamaChatRequestRejectedException() {
        super("Ollama rejected the request. Check that the selected model exists and supports chat.");
    }
}
