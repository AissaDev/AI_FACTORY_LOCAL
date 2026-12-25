package io.aifactorylocal.api.data;

public class AiEngineUnavailableException extends RuntimeException {
    public AiEngineUnavailableException() {
        super("The local AI Engine is unavailable. Check that the service is running and reachable.");
    }
}
