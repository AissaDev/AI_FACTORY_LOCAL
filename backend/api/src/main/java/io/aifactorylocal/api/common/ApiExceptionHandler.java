package io.aifactorylocal.api.common;

import io.aifactorylocal.api.job.InvalidJobStateException;
import io.aifactorylocal.api.job.JobNotFoundException;
import io.aifactorylocal.api.knowledge.KnowledgeRequestRejectedException;
import io.aifactorylocal.api.evaluation.EvaluationRequestRejectedException;
import io.aifactorylocal.api.data.AiEngineUnavailableException;
import io.aifactorylocal.api.data.DataPreparationRejectedException;
import io.aifactorylocal.api.project.ProjectNotFoundException;
import io.aifactorylocal.api.runtime.ollama.ModelRuntimeUnavailableException;
import io.aifactorylocal.api.runtime.ollama.OllamaChatRequestRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ProjectNotFoundException.class)
    ProblemDetail handleProjectNotFound(ProjectNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Project not found");
        return problem;
    }

    @ExceptionHandler(JobNotFoundException.class)
    ProblemDetail handleJobNotFound(JobNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Job not found");
        return problem;
    }

    @ExceptionHandler(InvalidJobStateException.class)
    ProblemDetail handleInvalidJobState(InvalidJobStateException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setTitle("Invalid job state");
        return problem;
    }

    @ExceptionHandler(OllamaChatRequestRejectedException.class)
    ProblemDetail handleChatRequestRejected(OllamaChatRequestRejectedException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, exception.getMessage());
        problem.setTitle("Ollama rejected the chat request");
        return problem;
    }

    @ExceptionHandler(ModelRuntimeUnavailableException.class)
    ProblemDetail handleRuntimeUnavailable(ModelRuntimeUnavailableException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
        problem.setTitle("Model runtime unavailable");
        return problem;
    }

    @ExceptionHandler(EvaluationRequestRejectedException.class)
    ProblemDetail handleEvaluationRequestRejected(EvaluationRequestRejectedException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, exception.getMessage());
        problem.setTitle("Model evaluation rejected");
        return problem;
    }

    @ExceptionHandler(KnowledgeRequestRejectedException.class)
    ProblemDetail handleKnowledgeRequestRejected(KnowledgeRequestRejectedException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, exception.getMessage());
        problem.setTitle("Knowledge request rejected");
        return problem;
    }

    @ExceptionHandler(DataPreparationRejectedException.class)
    ProblemDetail handleDataPreparationRejected(DataPreparationRejectedException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, exception.getMessage());
        problem.setTitle("Dataset preparation rejected");
        return problem;
    }

    @ExceptionHandler(AiEngineUnavailableException.class)
    ProblemDetail handleAiEngineUnavailable(AiEngineUnavailableException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
        problem.setTitle("AI Engine unavailable");
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        String detail = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setTitle("Request validation failed");
        return problem;
    }
}
