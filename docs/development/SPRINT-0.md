# Sprint 0 — Engineering foundation

## Goal

Establish a reproducible developer environment and prove that the three application layers can be built and tested independently.

## Scope

- [x] Define a modular local-first architecture.
- [x] Add a Maven multi-module backend with a domain module and Spring Boot API.
- [x] Expose a backend health endpoint and a focused MVC test.
- [x] Add a FastAPI AI Engine health endpoint and test.
- [x] Add a React + TypeScript + Vite dashboard shell.
- [x] Add local PostgreSQL, Qdrant and RabbitMQ services.
- [x] Add GitHub Actions verification jobs.
- [ ] Execute all builds in a clean environment and resolve any failures.
- [ ] Add dependency lockfiles and containerized application startup.
- [ ] Merge only after CI passes.

## Exit criteria

- Backend Maven verify succeeds on Java 21.
- Frontend production build succeeds on Node 22.
- AI Engine tests pass on Python 3.12.
- CI runs for pull requests targeting main.
- No secrets or private datasets are committed.
- README and architecture documentation match the implemented state.

## Explicit non-goals

This sprint does not implement real model training, RAG ingestion, remote provider calls, user authentication, multi-tenant isolation or production deployment. These require dedicated design, threat modeling and acceptance tests.
