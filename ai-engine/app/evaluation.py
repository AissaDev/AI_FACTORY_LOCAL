import re
import time
from collections import Counter
from typing import Any

import httpx
from pydantic import BaseModel, Field

from app.knowledge import KnowledgeEngineUnavailableError, KnowledgeRequestRejectedError

DEFAULT_TEMPERATURE = 0.2
DEFAULT_NUM_PREDICT = 256
MAX_EVALUATION_CASES = 5

_TOKEN_RE = re.compile(r"\w+", re.UNICODE)


class EvaluationCaseInput(BaseModel):
    prompt: str = Field(min_length=1, max_length=4000)
    reference_answer: str = Field(min_length=1, max_length=4000)


class ModelEvaluationRequest(BaseModel):
    model: str = Field(min_length=1, max_length=120)
    cases: list[EvaluationCaseInput] = Field(min_length=1, max_length=MAX_EVALUATION_CASES)
    temperature: float = Field(default=DEFAULT_TEMPERATURE, ge=0.0, le=2.0)
    num_predict: int = Field(default=DEFAULT_NUM_PREDICT, ge=1, le=512)


class EvaluationCaseResult(BaseModel):
    case_number: int
    prompt: str
    reference_answer: str
    generated_answer: str
    exact_match: bool
    token_f1: float
    duration_ms: int
    prompt_token_count: int | None
    generated_token_count: int | None


class EvaluationSummary(BaseModel):
    total_cases: int
    exact_matches: int
    exact_match_rate: float
    mean_token_f1: float
    average_latency_ms: int
    total_generated_tokens: int


class ModelEvaluationResponse(BaseModel):
    model: str
    results: list[EvaluationCaseResult]
    summary: EvaluationSummary


def _tokens(text: str) -> list[str]:
    return _TOKEN_RE.findall(text.casefold())


def _exact_match(expected: str, actual: str) -> bool:
    return _tokens(expected) == _tokens(actual)


def _token_f1(expected: str, actual: str) -> float:
    expected_tokens = _tokens(expected)
    actual_tokens = _tokens(actual)
    if not expected_tokens or not actual_tokens:
        return 0.0

    expected_counts = Counter(expected_tokens)
    actual_counts = Counter(actual_tokens)
    overlap = sum((expected_counts & actual_counts).values())
    if overlap == 0:
        return 0.0

    precision = overlap / len(actual_tokens)
    recall = overlap / len(expected_tokens)
    return round((2 * precision * recall) / (precision + recall), 4)


async def run_model_evaluation(
    request: ModelEvaluationRequest,
    client: httpx.AsyncClient,
    ollama_url: str,
) -> ModelEvaluationResponse:
    model = request.model.strip()
    if not model or "\r" in model or "\n" in model:
        raise KnowledgeRequestRejectedError("A valid local model name is required.")

    results: list[EvaluationCaseResult] = []

    # Evaluate serially so the benchmark does not overload local CPU/GPU memory.
    for index, case in enumerate(request.cases, start=1):
        payload: dict[str, Any] = {
            "model": model,
            "messages": [
                {
                    "role": "system",
                    "content": "Answer the question directly and accurately. Do not add unrelated commentary.",
                },
                {"role": "user", "content": case.prompt},
            ],
            "stream": False,
            "options": {
                "temperature": request.temperature,
                "num_predict": request.num_predict,
            },
        }

        started_at = time.perf_counter()
        try:
            response = await client.post(f"{ollama_url.rstrip('/')}/api/chat", json=payload)
        except httpx.RequestError as exception:
            raise KnowledgeEngineUnavailableError(
                "The local Ollama runtime could not be reached during evaluation."
            ) from exception

        if 400 <= response.status_code < 500:
            raise KnowledgeRequestRejectedError(
                "Ollama rejected the evaluation request. Check that the selected model is installed and supports chat."
            )
        if response.status_code >= 500:
            raise KnowledgeEngineUnavailableError("Ollama returned an error during model evaluation.")

        try:
            data = response.json()
            message = data.get("message") or {}
            answer = message.get("content")
        except (ValueError, AttributeError) as exception:
            raise KnowledgeEngineUnavailableError("Ollama returned an invalid evaluation response.") from exception

        duration_ms = max(0, round((time.perf_counter() - started_at) * 1000))
        if not isinstance(answer, str) or not answer.strip():
            raise KnowledgeEngineUnavailableError("Ollama returned an empty answer during evaluation.")

        results.append(EvaluationCaseResult(
            case_number=index,
            prompt=case.prompt,
            reference_answer=case.reference_answer,
            generated_answer=answer,
            exact_match=_exact_match(case.reference_answer, answer),
            token_f1=_token_f1(case.reference_answer, answer),
            duration_ms=duration_ms,
            prompt_token_count=data.get("prompt_eval_count"),
            generated_token_count=data.get("eval_count"),
        ))

    exact_matches = sum(1 for result in results if result.exact_match)
    mean_f1 = sum(result.token_f1 for result in results) / len(results)
    average_latency = round(sum(result.duration_ms for result in results) / len(results))
    total_generated_tokens = sum(result.generated_token_count or 0 for result in results)

    return ModelEvaluationResponse(
        model=model,
        results=results,
        summary=EvaluationSummary(
            total_cases=len(results),
            exact_matches=exact_matches,
            exact_match_rate=round(exact_matches / len(results), 4),
            mean_token_f1=round(mean_f1, 4),
            average_latency_ms=average_latency,
            total_generated_tokens=total_generated_tokens,
        ),
    )
