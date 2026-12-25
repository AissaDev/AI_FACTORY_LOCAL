# Job Execution Engine — foundation

## Purpose

The Job Execution Engine is the control-plane record of long-running AI work. It gives the UI and API one durable lifecycle for data preparation, RAG ingestion, training and evaluation.

This increment deliberately separates **job tracking** from **job execution**. Jobs are persisted and created in `QUEUED`; a later worker integration will claim queued jobs, execute them and persist progress, results and failure details. The current API does not claim that training or ingestion has started.

## Lifecycle

- `QUEUED`: accepted and waiting for a worker.
- `RUNNING`: claimed by a worker (reserved for the worker integration).
- `SUCCEEDED`: worker completed successfully (reserved for the worker integration).
- `FAILED`: worker failed (reserved for the worker integration).
- `CANCELLED`: cancellation was requested before a terminal state.

Terminal states are immutable through the current public API. A future worker must use guarded, transactional transitions so that a late worker result cannot overwrite `CANCELLED`.

## API

- `POST /api/v1/jobs` — create a job and return `201 Created` with `QUEUED` status.
- `GET /api/v1/jobs?projectId={uuid}` — list a project's jobs, newest first.
- `GET /api/v1/jobs/{id}` — retrieve one job.
- `POST /api/v1/jobs/{id}/cancel` — cancel a non-terminal job.

## Persistence

Flyway migration V2 creates the jobs table and indexes jobs by project/time and status/time. Jobs reference projects and are removed if the owning project is deleted.

## Next increment

1. Add worker claiming with optimistic/conditional state transitions.
2. Add progress events and structured result/error payloads.
3. Connect RabbitMQ using an outbox or equivalent reliable dispatch strategy.
4. Implement a Python AI Engine job contract and idempotent handlers.
5. Expose live updates to the frontend using Server-Sent Events.
6. Add authorization and workspace isolation before multi-user exposure.
