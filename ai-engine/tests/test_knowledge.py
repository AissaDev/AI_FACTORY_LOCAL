import asyncio
import json
import uuid

import httpx
import pytest
from fastapi.testclient import TestClient

from app.knowledge import (
    KnowledgeChatRequest,
    KnowledgeRequestRejectedError,
    KnowledgeSearchRequest,
    chat_with_knowledge,
    ingest_document,
    search_knowledge,
)
from app.main import app


def test_ingests_markdown_into_a_new_qdrant_collection() -> None:
    knowledge_base_id = uuid.uuid4()
    requests: list[httpx.Request] = []

    def handler(request: httpx.Request) -> httpx.Response:
        requests.append(request)
        if request.url.host == "ollama.test" and request.url.path == "/api/embed":
            body = json.loads(request.content)
            assert body["model"] == "nomic-embed-text"
            assert body["input"] == ["Local AI systems keep private data on the user's infrastructure."]
            return httpx.Response(200, json={"embeddings": [[0.1, 0.2, 0.3]]})

        if request.method == "GET" and request.url.path.startswith("/collections/"):
            return httpx.Response(404, json={"status": "not found"})

        if request.method == "PUT" and request.url.path.startswith("/collections/") and request.url.path.endswith("/points"):
            points = json.loads(request.content)["points"]
            assert len(points) == 1
            assert points[0]["payload"]["file_name"] == "security.md"
            assert points[0]["payload"]["text"].startswith("Local AI systems")
            assert len(points[0]["vector"]) == 3
            return httpx.Response(200, json={"result": {"status": "completed"}})

        if request.method == "POST" and request.url.path.endswith("/points/delete"):
            body = json.loads(request.content)
            assert body["filter"]["must"][0]["key"] == "file_name"
            assert body["filter"]["must_not"][0]["key"] == "document_id"
            return httpx.Response(200, json={"result": {"status": "completed"}})

        if request.method == "PUT" and request.url.path.startswith("/collections/"):
            body = json.loads(request.content)
            assert body["vectors"] == {"size": 3, "distance": "Cosine"}
            return httpx.Response(200, json={"result": True})

        raise AssertionError(f"Unexpected request: {request.method} {request.url}")

    async def scenario():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            return await ingest_document(
                knowledge_base_id,
                r"..\\private\\security.md",
                b"Local AI systems keep private data on the user's infrastructure.",
                "nomic-embed-text",
                client,
                ollama_url="http://ollama.test",
                qdrant_url="http://qdrant.test",
            )

    result = asyncio.run(scenario())

    assert result.knowledge_base_id == str(knowledge_base_id)
    assert result.file_name == "security.md"
    assert result.chunk_count == 1
    assert result.vector_size == 3
    assert len(requests) == 5


def test_retrieves_ranked_passages_from_qdrant() -> None:
    knowledge_base_id = uuid.uuid4()

    def handler(request: httpx.Request) -> httpx.Response:
        if request.url.host == "ollama.test" and request.url.path == "/api/embed":
            return httpx.Response(200, json={"embeddings": [[0.3, 0.2, 0.1]]})
        if request.method == "GET" and request.url.path.startswith("/collections/"):
            return httpx.Response(200, json={
                "result": {"config": {"params": {"vectors": {"size": 3}}}}
            })
        if request.method == "POST" and request.url.path.endswith("/points/search"):
            body = json.loads(request.content)
            assert body["limit"] == 2
            assert body["with_payload"] is True
            return httpx.Response(200, json={"result": [{
                "score": 0.91,
                "payload": {
                    "document_id": "doc-1",
                    "file_name": "security.md",
                    "chunk_index": 0,
                    "text": "Private deployments keep customer data on-premise.",
                },
            }]})
        raise AssertionError(f"Unexpected request: {request.method} {request.url}")

    async def scenario():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            return await search_knowledge(
                knowledge_base_id,
                KnowledgeSearchRequest(query="Where does data stay?", top_k=2),
                client,
                ollama_url="http://ollama.test",
                qdrant_url="http://qdrant.test",
            )

    result = asyncio.run(scenario())

    assert len(result.results) == 1
    assert result.results[0].file_name == "security.md"
    assert result.results[0].score == pytest.approx(0.91)
    assert "on-premise" in result.results[0].text


def test_rag_chat_uses_retrieved_context_and_returns_citations() -> None:
    knowledge_base_id = uuid.uuid4()
    chat_requests: list[dict] = []

    def handler(request: httpx.Request) -> httpx.Response:
        if request.url.host == "ollama.test" and request.url.path == "/api/embed":
            return httpx.Response(200, json={"embeddings": [[0.1, 0.2, 0.3]]})
        if request.method == "GET" and request.url.path.startswith("/collections/"):
            return httpx.Response(200, json={
                "result": {"config": {"params": {"vectors": {"size": 3}}}}
            })
        if request.method == "POST" and request.url.path.endswith("/points/search"):
            return httpx.Response(200, json={"result": [{
                "score": 0.88,
                "payload": {
                    "document_id": "doc-42",
                    "file_name": "privacy.md",
                    "chunk_index": 3,
                    "text": "All inference requests are routed to the configured local runtime.",
                },
            }]})
        if request.url.host == "ollama.test" and request.url.path == "/api/chat":
            body = json.loads(request.content)
            chat_requests.append(body)
            assert body["model"] == "qwen2.5:7b"
            assert "configured local runtime" in body["messages"][1]["content"]
            return httpx.Response(200, json={
                "message": {"role": "assistant", "content": "Inference stays on the configured local runtime [1]."}
            })
        raise AssertionError(f"Unexpected request: {request.method} {request.url}")

    async def scenario():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            return await chat_with_knowledge(
                knowledge_base_id,
                KnowledgeChatRequest(
                    query="Where are prompts processed?",
                    embedding_model="nomic-embed-text",
                    generation_model="qwen2.5:7b",
                ),
                client,
                ollama_url="http://ollama.test",
                qdrant_url="http://qdrant.test",
            )

    result = asyncio.run(scenario())

    assert result.answer.endswith("[1].")
    assert len(result.citations) == 1
    assert result.citations[0].file_name == "privacy.md"
    assert len(chat_requests) == 1


def test_rejects_non_text_documents_before_contacting_services() -> None:
    async def scenario():
        async with httpx.AsyncClient(transport=httpx.MockTransport(
            lambda request: (_ for _ in ()).throw(AssertionError("No external request expected"))
        )) as client:
            return await ingest_document(
                uuid.uuid4(),
                "document.pdf",
                b"not supported",
                "nomic-embed-text",
                client,
                ollama_url="http://ollama.test",
                qdrant_url="http://qdrant.test",
            )

    with pytest.raises(KnowledgeRequestRejectedError, match="Only UTF-8"):
        asyncio.run(scenario())


def test_returns_clear_message_when_no_passage_is_found() -> None:
    knowledge_base_id = uuid.uuid4()

    def handler(request: httpx.Request) -> httpx.Response:
        if request.url.host == "ollama.test" and request.url.path == "/api/embed":
            return httpx.Response(200, json={"embeddings": [[0.1, 0.2, 0.3]]})
        if request.method == "GET" and request.url.path.startswith("/collections/"):
            return httpx.Response(200, json={
                "result": {"config": {"params": {"vectors": {"size": 3}}}}
            })
        if request.method == "POST" and request.url.path.endswith("/points/search"):
            return httpx.Response(200, json={"result": []})
        raise AssertionError(f"Unexpected request: {request.method} {request.url}")

    async def scenario():
        async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
            return await chat_with_knowledge(
                knowledge_base_id,
                KnowledgeChatRequest(
                    query="Unindexed topic?",
                    embedding_model="nomic-embed-text",
                    generation_model="qwen2.5:7b",
                ),
                client,
                ollama_url="http://ollama.test",
                qdrant_url="http://qdrant.test",
            )

    result = asyncio.run(scenario())
    assert result.citations == []
    assert "could not find supporting passages" in result.answer


def test_knowledge_upload_route_rejects_unsupported_document_types() -> None:
    client = TestClient(app)
    response = client.post(
        f"/api/v1/knowledge-bases/{uuid.uuid4()}/documents",
        content=b"not a text document",
        headers={"Content-Type": "text/plain", "X-Filename": "document.pdf"},
    )
    assert response.status_code == 422
