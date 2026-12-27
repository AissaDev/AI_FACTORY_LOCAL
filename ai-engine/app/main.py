from collections.abc import AsyncIterator
from datetime import datetime, timezone
from uuid import UUID

import httpx
from fastapi import Depends, FastAPI, Header, HTTPException, Request
from pydantic import BaseModel

from app.data_preparation import (
    MAX_CSV_BYTES,
    DataPreparationResponse,
    InvalidDatasetError,
    prepare_csv_content,
)
from app.evaluation import ModelEvaluationRequest, ModelEvaluationResponse, run_model_evaluation
from app.knowledge import (
    MAX_DOCUMENT_BYTES,
    OLLAMA_BASE_URL,
    KnowledgeChatRequest,
    KnowledgeChatResponse,
    KnowledgeDocumentResponse,
    KnowledgeEngineUnavailableError,
    KnowledgeRequestRejectedError,
    KnowledgeSearchRequest,
    KnowledgeSearchResponse,
    chat_with_knowledge,
    ingest_document,
    search_knowledge,
)

app = FastAPI(
    title="AI Factory Local AI Engine",
    version="0.1.0",
    description="Local AI execution engine for data, RAG, training and evaluation jobs.",
)


class HealthResponse(BaseModel):
    status: str
    service: str
    version: str
    timestamp: datetime


async def get_ai_http_client() -> AsyncIterator[httpx.AsyncClient]:
    timeout = httpx.Timeout(120.0, connect=3.0)
    async with httpx.AsyncClient(timeout=timeout) as client:
        yield client


@app.get("/health", response_model=HealthResponse, tags=["system"])
async def health() -> HealthResponse:
    return HealthResponse(
        status="UP",
        service="ai-factory-local-ai-engine",
        version=app.version,
        timestamp=datetime.now(timezone.utc),
    )


@app.post(
    "/api/v1/data/prepare",
    response_model=DataPreparationResponse,
    tags=["data"],
)
async def prepare_data(
    request: Request,
    x_filename: str = Header(default="dataset.csv", alias="X-Filename"),
) -> DataPreparationResponse:
    content = bytearray()
    async for chunk in request.stream():
        content.extend(chunk)
        if len(content) > MAX_CSV_BYTES:
            raise HTTPException(status_code=413, detail="The CSV exceeds the 10 MB processing limit.")

    try:
        return prepare_csv_content(bytes(content), x_filename)
    except InvalidDatasetError as exception:
        raise HTTPException(status_code=422, detail=str(exception)) from exception


@app.post(
    "/api/v1/knowledge-bases/{knowledge_base_id}/documents",
    response_model=KnowledgeDocumentResponse,
    tags=["knowledge"],
)
async def add_knowledge_document(
    knowledge_base_id: UUID,
    request: Request,
    client: httpx.AsyncClient = Depends(get_ai_http_client),
    x_filename: str = Header(default="document.txt", alias="X-Filename"),
    x_embedding_model: str = Header(default="nomic-embed-text", alias="X-Embedding-Model"),
) -> KnowledgeDocumentResponse:
    content = bytearray()
    async for chunk in request.stream():
        content.extend(chunk)
        if len(content) > MAX_DOCUMENT_BYTES:
            raise HTTPException(status_code=413, detail="Documents are limited to 5 MB per upload.")

    try:
        return await ingest_document(
            knowledge_base_id,
            x_filename,
            bytes(content),
            x_embedding_model,
            client,
        )
    except KnowledgeRequestRejectedError as exception:
        raise HTTPException(status_code=422, detail=str(exception)) from exception
    except KnowledgeEngineUnavailableError as exception:
        raise HTTPException(status_code=503, detail=str(exception)) from exception


@app.post(
    "/api/v1/knowledge-bases/{knowledge_base_id}/search",
    response_model=KnowledgeSearchResponse,
    tags=["knowledge"],
)
async def search_knowledge_base(
    knowledge_base_id: UUID,
    payload: KnowledgeSearchRequest,
    client: httpx.AsyncClient = Depends(get_ai_http_client),
) -> KnowledgeSearchResponse:
    try:
        return await search_knowledge(knowledge_base_id, payload, client)
    except KnowledgeRequestRejectedError as exception:
        raise HTTPException(status_code=422, detail=str(exception)) from exception
    except KnowledgeEngineUnavailableError as exception:
        raise HTTPException(status_code=503, detail=str(exception)) from exception


@app.post(
    "/api/v1/knowledge-bases/{knowledge_base_id}/chat",
    response_model=KnowledgeChatResponse,
    tags=["knowledge"],
)
async def chat_with_knowledge_base(
    knowledge_base_id: UUID,
    payload: KnowledgeChatRequest,
    client: httpx.AsyncClient = Depends(get_ai_http_client),
) -> KnowledgeChatResponse:
    try:
        return await chat_with_knowledge(knowledge_base_id, payload, client)
    except KnowledgeRequestRejectedError as exception:
        raise HTTPException(status_code=422, detail=str(exception)) from exception
    except KnowledgeEngineUnavailableError as exception:
        raise HTTPException(status_code=503, detail=str(exception)) from exception



@app.post(
    "/api/v1/evaluations/run",
    response_model=ModelEvaluationResponse,
    tags=["evaluation"],
)
async def run_evaluation(
    payload: ModelEvaluationRequest,
    client: httpx.AsyncClient = Depends(get_ai_http_client),
) -> ModelEvaluationResponse:
    try:
        return await run_model_evaluation(payload, client, OLLAMA_BASE_URL)
    except KnowledgeRequestRejectedError as exception:
        raise HTTPException(status_code=422, detail=str(exception)) from exception
    except KnowledgeEngineUnavailableError as exception:
        raise HTTPException(status_code=503, detail=str(exception)) from exception
