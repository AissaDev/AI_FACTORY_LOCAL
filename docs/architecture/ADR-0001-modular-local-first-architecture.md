# ADR-0001: Modular local-first architecture

- **Status:** Accepted
- **Date:** 2026-12-25
- **Decision owners:** AI_FACTORY_LOCAL maintainers

## Context

AI_FACTORY_LOCAL must support local and on-premise model workflows while remaining extensible across model runtimes, datasets, retrieval systems and training frameworks. The product needs a responsive user interface and a reliable control plane for long-running jobs.

A single large application would couple UI concerns, business orchestration and ML execution. A premature microservice architecture would add deployment and operational complexity before the domain boundaries are understood.

## Decision

Adopt a modular architecture with three independently buildable application areas:

1. **Frontend:** React and TypeScript for the user workspace.
2. **Control plane:** Java 21 and Spring Boot, organized as a Maven multi-module backend. It owns users, projects, configuration, permissions, job lifecycle, audit and orchestration.
3. **AI Engine:** Python services for data processing, retrieval, model adaptation, evaluation and inference integrations.

Use explicit HTTP contracts initially. Introduce asynchronous messaging for long-running jobs and events when the first workflow requires it. PostgreSQL stores transactional metadata; Qdrant is the initial vector-search candidate. Model and dataset artifacts are stored separately from relational metadata.

## Principles

- Local-first; remote providers are opt-in and governed.
- Keep secrets out of source control and logs.
- Do not let the browser invoke arbitrary local shell commands.
- AI agents propose plans; privileged or destructive operations require authorization.
- Persist job state and make execution observable and reproducible.
- Choose RAG, fine-tuning or classical ML based on the task, not by defaulting every problem to LLM fine-tuning.
- Avoid introducing additional services until a concrete scaling or isolation requirement exists.

## Consequences

The repository has separate frontend, backend and AI-engine workspaces. Contracts and integration tests will be added as workflows are implemented. The initial local infrastructure includes PostgreSQL, Qdrant and RabbitMQ, but the application can be developed incrementally without requiring all services at startup.
