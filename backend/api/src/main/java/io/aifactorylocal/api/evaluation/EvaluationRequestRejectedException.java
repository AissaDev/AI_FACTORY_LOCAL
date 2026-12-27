package io.aifactorylocal.api.evaluation;

public class EvaluationRequestRejectedException extends RuntimeException {
    public EvaluationRequestRejectedException(String message) {
        super(message);
    }
}
