from datetime import datetime, timezone

from fastapi import FastAPI, Header, HTTPException, Request

from app.data_preparation import (
    MAX_CSV_BYTES,
    DataPreparationResponse,
    InvalidDatasetError,
    prepare_csv_content,
)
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
