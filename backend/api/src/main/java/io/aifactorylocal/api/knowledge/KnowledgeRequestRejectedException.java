package io.aifactorylocal.api.knowledge;

public class KnowledgeRequestRejectedException extends RuntimeException {
    public KnowledgeRequestRejectedException(String message) {
        super(message);
    }

    public KnowledgeRequestRejectedException(String message, Throwable cause) {
        super(message, cause);
    }
}
