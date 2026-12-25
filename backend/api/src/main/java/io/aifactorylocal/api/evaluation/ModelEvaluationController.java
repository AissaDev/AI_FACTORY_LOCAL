package io.aifactorylocal.api.evaluation;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/evaluations")
public class ModelEvaluationController {

    private final ModelEvaluationService evaluationService;

    public ModelEvaluationController(ModelEvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @PostMapping("/run")
    public EvaluationRunResponse run(@Valid @RequestBody EvaluationRunRequest request) {
        return evaluationService.run(request);
    }
}
