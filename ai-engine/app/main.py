from datetime import datetime, timezone

from fastapi import FastAPI
from pydantic import BaseModel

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


@app.get("/health", response_model=HealthResponse, tags=["system"])
async def health() -> HealthResponse:
    return HealthResponse(
        status="UP",
        service="ai-factory-local-ai-engine",
        version=app.version,
        timestamp=datetime.now(timezone.utc),
    )
