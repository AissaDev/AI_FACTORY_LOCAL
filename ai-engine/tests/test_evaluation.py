import asyncio
import json

import httpx
import pytest
from fastapi.testclient import TestClient

from app.evaluation import ModelEvaluationRequest, run_model_evaluation
from app.knowledge import KnowledgeEngineUnavailableError, KnowledgeRequestRejectedError
from app.main import app


def test_runs_local_cases_and_calculates_exact_match_and_token_f1() -> None:
    requested_models: list[str] = []
    answers = [
        ("The sky is blue.", 14, 5),
        ("Paris is capital of France", 18, 6),
    ]

    def handler(request: httpx.Request) -> httpx.Response:
        body = json.loads(request.content)
        requested_models.append(body["model"])
        assert body["stream"] is False
        assert body["options"]["num_predict"] == 256
        answer, prompt_tokens, generated_tokens = answers[len(requested_models) - 1]
        return httpx.Response(200, json={
            "model": body["model"],
            "message": {"role": "assistant", "content": answer},
            "prompt_eval_count": prompt_tokens,
            "eval_count": generated_tokens,
        })

    async def scenario():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            return await run_model_evaluation(
                ModelEvaluationRequest(
                    model="qwen2.5:7b",
                    cases=[
                        {
                            "prompt": "What color is the sky?",
                            "reference_answer": "The sky is blue.",
                        },
                        {
                            "prompt": "What is the capital of France?",
                            "reference_answer": "Paris is the capital of France",
                        },
                    ],
                ),
                client,
                "http://ollama.test",
            )

    result = asyncio.run(scenario())

    assert requested_models == ["qwen2.5:7b", "qwen2.5:7b"]
    assert result.summary.total_cases == 2
    assert result.summary.exact_matches == 1
    assert result.summary.exact_match_rate == 0.5
    assert result.results[0].token_f1 == 1.0
    assert result.results[0].exact_match is True
    assert result.results[1].token_f1 == pytest.approx(0.9091)
    assert result.results[1].exact_match is False
    assert result.summary.total_generated_tokens == 11
    assert all(result_case.duration_ms >= 0 for result_case in result.results)


def test_rejects_unknown_model_without_reporting_a_fake_result() -> None:
    def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(404, json={"error": "model not found"})

    async def scenario():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            return await run_model_evaluation(
                ModelEvaluationRequest(
                    model="missing-model",
                    cases=[{"prompt": "Question?", "reference_answer": "Answer"}],
                ),
                client,
                "http://ollama.test",
            )

    with pytest.raises(KnowledgeRequestRejectedError, match="selected model is installed"):
        asyncio.run(scenario())


def test_maps_ollama_server_errors_to_unavailable() -> None:
    def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(500, json={"error": "runtime failure"})

    async def scenario():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            return await run_model_evaluation(
                ModelEvaluationRequest(
                    model="qwen2.5:7b",
                    cases=[{"prompt": "Question?", "reference_answer": "Answer"}],
                ),
                client,
                "http://ollama.test",
            )

    with pytest.raises(KnowledgeEngineUnavailableError, match="Ollama returned an error"):
        asyncio.run(scenario())


def test_rejects_more_than_ten_cases_at_the_api_boundary() -> None:
    client = TestClient(app)
    response = client.post(
        "/api/v1/evaluations/run",
        json={
            "model": "qwen2.5:7b",
            "cases": [
                {"prompt": f"Question {index}", "reference_answer": f"Answer {index}"}
                for index in range(6)
            ],
        },
    )
    assert response.status_code == 422
