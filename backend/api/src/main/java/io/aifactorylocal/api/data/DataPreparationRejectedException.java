package io.aifactorylocal.api.data;

public class DataPreparationRejectedException extends RuntimeException {
    public DataPreparationRejectedException(String message) {
        super(message);
    }

    public DataPreparationRejectedException(String message, Throwable cause) {
        super(message, cause);
    }
}
