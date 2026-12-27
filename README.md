# AI_FACTORY_LOCAL

<p align="center">
  <img src="docs/assets/ai-factory-local-banner.svg" alt="AI_FACTORY_LOCAL — Your Local AI Model Factory" width="100%" />
</p>

<p align="center">
  <strong>Your local AI model factory.</strong><br/>
  Create, train, improve, evaluate and deploy specialized AI solutions — using your own models, datasets and knowledge.
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-AGPL--3.0-blue.svg" alt="AGPL-3.0 License"></a>
  <img src="https://img.shields.io/badge/Local--First-Designed-success" alt="Local first">
  <img src="https://img.shields.io/badge/Status-Early%20Development-orange" alt="Early development">
  <img src="https://img.shields.io/badge/Architecture-Modular-informational" alt="Modular architecture">
</p>

<p align="center">
  <a href="#vision">Vision</a> ·
  <a href="#what-can-you-build">Capabilities</a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="#roadmap">Roadmap</a> ·
  <a href="#license">License</a>
</p>

---

## Vision

**AI_FACTORY_LOCAL is an open-source platform designed to industrialize the creation, customization and operation of AI models in local, private and on-premise environments.**

The goal is to make advanced AI workflows accessible through a modern, intelligent interface — so that an individual, developer, consultant or company can start with an existing model, private data, or both, and turn them into a specialized AI solution.

Instead of forcing users to assemble disconnected tools, AI_FACTORY_LOCAL aims to bring the AI production lifecycle into one workspace:

**Connect → Prepare → Build → Train → Evaluate → Improve → Deploy.**

The platform is designed for organizations that need control over their data, infrastructure, model lifecycle and external AI connections. Local execution is the default direction; remote providers can be connected deliberately when a use case and data policy permit it.

> **Project status:** early development. This repository is being initialized. The capabilities below describe the target product and roadmap; they must not be interpreted as already implemented.

## What can you build?

AI_FACTORY_LOCAL is intended to support several starting points and production paths.

### 1. Improve an existing model

Connect a compatible local model or inference runtime, then choose how to improve the solution:

- **RAG:** connect private documents and knowledge sources so the model can retrieve relevant, updateable information without changing its weights.
- **Fine-tuning:** adapt a compatible pretrained model with curated examples using methods such as LoRA or QLoRA.
- **Prompt and tool orchestration:** improve task behavior through structured prompts, tools and controlled workflows.
- **Evaluation-driven iteration:** compare the original and improved solution against the same task-specific test set.

### 2. Create a specialized model from data

Start with a dataset and a clearly defined task. The platform aims to help users profile and prepare data, select a suitable model family, configure an experiment, train, evaluate and version the result.

Supported task families will be introduced incrementally, for example:

- classification and regression on structured data;
- forecasting and other time-dependent tasks;
- text classification and information extraction;
- fine-tuning compatible language models on curated instruction data.

**Not every dataset should train an LLM.** The platform should recommend a method based on the task, data shape, quality, available compute and evaluation criteria.

### 3. Build a complete AI solution

Combine an existing LLM, one or more RAG knowledge bases, specialized models, tools and AI agents into a solution tailored to a business or personal workflow.

## Product studios

| Studio | Purpose |
|---|---|
| **Dashboard** | Monitor projects, jobs, training progress, hardware resources and system health. |
| **Model Hub** | Register, inspect, connect and version local models and approved inference providers. |
| **Data Studio** | Import, profile, clean, validate, transform and version datasets. |
| **Knowledge Studio** | Manage documents, connectors, embeddings, vector indexes and RAG pipelines. |
| **Training Studio** | Configure, launch, monitor and reproduce ML and LLM training experiments. |
| **Agent Studio** | Configure AI assistants for planning, data preparation, synthetic data generation and evaluation. |
| **AI Chat / Copilot** | Guide workflows through natural language from within the relevant workspace. |
| **Evaluation Lab** | Run benchmarks, compare versions, inspect quality and collect human feedback. |
| **Deploy & Export** | Package, version, export and deploy approved models and AI applications. |
| **Security & Governance** | Manage users, permissions, secrets, audit trails and data-flow policies. |

## AI-assisted workflows: an AI that helps improve another AI

A key ambition is to let users work with both manual controls and AI-guided workflows.

A user should be able to describe an objective in natural language, for example:

> "Use these approved support documents to build a local assistant. Detect personal information, prepare a knowledge base, connect my local model and create an evaluation set for the most common support questions."

The platform's assistant should then:

1. clarify the objective and inspect the available resources;
2. recommend a strategy and explain its trade-offs;
3. propose a concrete execution plan and configuration;
4. prepare data and evaluation assets;
5. request authorization before sensitive, destructive, expensive or externally connected operations;
6. orchestrate the approved jobs and report progress;
7. compare results and recommend the next improvement.

Potential agent roles include a **Planner**, **Dataset Analyst**, **Data Preparation Agent**, **Knowledge Curator**, **Training Assistant**, **Evaluation Agent** and **Optimization Advisor**. Agents may use local teacher models or explicitly configured remote AI providers, subject to the workspace's data policies.

An AI agent does not magically train another model by conversation alone: it coordinates concrete data, training, retrieval and evaluation pipelines. Human review and reproducible experiments remain essential.

## Local-first, privacy and data sovereignty

Privacy is an architectural requirement, not just a dashboard badge.

- Local and on-premise operation are first-class deployment targets.
- No remote AI provider should receive private data unless the user or administrator explicitly configures and authorizes that data flow.
- Provider connections, credentials and permissions must be managed separately from project data.
- Dataset preparation should support validation, minimization and PII detection or masking where appropriate.
- Jobs, model artifacts, datasets and important actions should be traceable.
- Access control, retention, deletion and audit capabilities must be designed for multi-user and enterprise deployments.

Anonymization reduces risk but cannot guarantee that re-identification is impossible. Organizations remain responsible for assessing their legal basis, security controls and applicable privacy obligations.

## Architecture

The target design separates the application control plane from the AI execution engine.

```text
┌───────────────────────────────────────────────────────────────┐
│                  FRONTEND — React + TypeScript                │
│ Dashboard · Models · Data · Knowledge · Training · Agents     │
└───────────────────────────────┬───────────────────────────────┘
                                │ REST · SSE · WebSocket
┌───────────────────────────────▼───────────────────────────────┐
│              BACKEND — Spring Boot Control Plane              │
│ Workspaces · Projects · Registry · Jobs · Permissions · Audit │
└───────────────────────────────┬───────────────────────────────┘
                                │ Internal API · Events · Queue
┌───────────────────────────────▼───────────────────────────────┐
│                    PYTHON — AI ENGINE                         │
│ Data pipelines · RAG · Fine-tuning · ML · Evaluation           │
└───────────────────────────────┬───────────────────────────────┘
                                │
┌───────────────────────────────▼───────────────────────────────┐
│ PostgreSQL · Qdrant · Artifact Storage · RabbitMQ              │
│ Local inference runtimes · ML frameworks · CPU / GPU            │
└───────────────────────────────────────────────────────────────┘
```

### Initial technology direction

| Area | Planned technologies |
|---|---|
| Frontend | React, TypeScript, Vite |
| Backend / control plane | Java 21+, Spring Boot, Maven multi-module |
| AI engine | Python, FastAPI, PyTorch |
| LLM adaptation | Hugging Face Transformers, PEFT, TRL, LoRA / QLoRA |
| RAG | Qdrant, embedding and retrieval adapters, LlamaIndex or equivalent |
| Metadata | PostgreSQL, Flyway |
| Artifact storage | Local filesystem initially; S3-compatible storage when needed |
| Asynchronous jobs | RabbitMQ |
| Local inference | Ollama, llama.cpp and/or vLLM integrations |
| Packaging | Docker, Docker Compose |

These are initial technology directions. Each dependency and integration will be validated for compatibility, security, resource requirements and license terms before adoption.

### Architectural principles

- **Modular first:** clear domain boundaries and contracts; avoid premature microservice sprawl.
- **Local-first:** core workflows should not depend on a mandatory cloud service.
- **Provider-neutral:** avoid hard-coding the platform to one model vendor or runtime.
- **Reproducible:** record dataset versions, model revisions, configurations, seeds where applicable, metrics and artifacts.
- **Observable:** jobs expose meaningful states, logs, metrics, cancellation and failure information.
- **Human-governed:** permissions and approval gates protect sensitive operations.
- **Extensible:** add model families, data connectors and training strategies through explicit interfaces.

## Roadmap

### Foundation
- [ ] Repository conventions and architecture decision records
- [ ] React + TypeScript application shell and design system
- [ ] Spring Boot modular backend skeleton
- [ ] Python AI Engine skeleton and service contract
- [ ] Docker Compose development environment
- [ ] PostgreSQL migrations and health checks

### First working vertical slice
- [ ] Create workspaces and projects
- [ ] Register and connect a local inference runtime
- [ ] Import and inspect documents or a dataset
- [ ] Create a local RAG knowledge base
- [ ] Chat with a model using retrieved context
- [ ] Run a small reproducible evaluation
- [ ] Monitor job status, logs and stored artifacts

### Model Factory
- [ ] Dataset profiling, validation and preparation
- [ ] Classical ML training workflows
- [ ] Supported LLM fine-tuning workflows
- [ ] Experiment comparison and model versioning
- [ ] Resource-aware execution and checkpoint management
- [ ] Export and local deployment

### Agent-assisted intelligence
- [ ] Natural-language project assistant
- [ ] Planning and dataset-analysis agents
- [ ] Data preparation and knowledge-curation agents
- [ ] Evaluation and optimization agents
- [ ] Human approval, permissions and audit for agent actions

### Enterprise readiness
- [ ] Multi-user workspaces and role-based access control
- [ ] Secure provider and database connectors
- [ ] Governance, audit and retention controls
- [ ] On-premise installation and operational documentation
- [ ] Monitoring, backup and recovery guidance

## Repository layout

The repository will grow incrementally toward this structure:

```text
AI_FACTORY_LOCAL/
├── frontend/          # React + TypeScript application
├── backend/           # Spring Boot modular control plane
├── ai-engine/         # Python AI / ML execution engine
├── infrastructure/    # Docker, databases and local services
├── docs/              # Architecture, decisions and guides
├── .editorconfig
├── .gitignore
├── CONTRIBUTING.md
├── LICENSE
└── README.md
```

Only directories and modules that have a working implementation will be added; this target layout is not a claim that the full platform already exists.

## Getting involved

The project welcomes thoughtful discussions, bug reports, documentation improvements and code contributions.

Before contributing:

- Open an issue to discuss substantial changes.
- Never commit credentials, private datasets, personal information or model files without explicit authorization.
- Use synthetic or explicitly licensed sample data in tests and examples.
- Document external services and any data leaving the local environment.
- Add tests and update documentation for behavior changes.
- Check the license terms of models, datasets and third-party dependencies independently.

See [CONTRIBUTING.md](CONTRIBUTING.md) for contribution guidelines.

## License

AI_FACTORY_LOCAL is licensed under the **GNU Affero General Public License v3.0 only (AGPL-3.0-only)**. See the [LICENSE](LICENSE) file.

AGPL-3.0 is a strong copyleft open-source license. It permits use, modification, distribution and commercial use subject to its conditions. When you convey covered modified versions, the license requires compliance with its source-code and notice obligations. Section 13 also addresses users interacting with a modified version remotely over a network.

**Open source does not mean public domain.** Copyright in original source code and creative assets remains with their respective rightsholders, subject to the license grants. The AGPL license does not grant permission to use project trademarks, logos or branding. No trademark license is granted by this repository.

The general idea of a local AI factory is not owned through copyright. The project name, logo, original code and documentation are separate matters; trademark, patent and contributor-rights strategies require their own review. This README is informational and is not legal advice.

## Project identity

**AI_FACTORY_LOCAL** — Your local AI model factory.

Build specialized AI. Keep control of your data.


## Secure local container defaults

The Docker Compose stack is intended for local development. Published service ports are bound to `127.0.0.1` by default, so PostgreSQL, Qdrant, RabbitMQ and the AI Engine are not exposed on every network interface. Compose also refuses to start PostgreSQL or RabbitMQ when their passwords are missing.

Create a local environment file and generate unique credentials:

```bash
cp .env.example .env
# Generate a password for PostgreSQL and paste it into POSTGRES_PASSWORD:
openssl rand -hex 32
# Generate a different password for RabbitMQ and paste it into RABBITMQ_PASSWORD:
openssl rand -hex 32
docker compose up -d
```

Keep `.env` private and never commit it. The example file intentionally contains empty password values. If a service must be reachable from another machine, change its host binding deliberately and place it behind an appropriately secured network boundary. Loopback binding and local credentials are development safeguards, not a production security configuration; authentication, TLS, backups, network policy and secret management still need to be designed for each deployment.

## First local model connection (Ollama)

The Model Hub foundation can discover models from a local [Ollama](https://ollama.com/) runtime. Install and start Ollama on the same machine as the Spring Boot API, then pull at least one model:

```bash
ollama pull qwen2.5:7b
```

Start the API with the default endpoint `http://localhost:11434`, or override it with the `OLLAMA_BASE_URL` environment variable. The browser never calls Ollama directly; requests pass through the backend adapter.

Available endpoints:

- `GET /api/v1/model-runtimes/ollama/status` — connection status and discovered model count.
- `GET /api/v1/model-runtimes/ollama/models` — installed model metadata.

If Ollama is unavailable, the API returns HTTP 503 with a Problem Details response. This integration is a local model-discovery adapter; model inference, generation and training orchestration are separate roadmap items.


## Local chat inference

The Model Hub now exposes a non-streaming chat endpoint for models installed in the configured local Ollama runtime. The dashboard's **Local AI Chat** panel uses this endpoint; the browser never connects directly to Ollama.

- `POST /api/v1/model-runtimes/ollama/chat`
- The request accepts a local model name, a bounded list of chat messages, and optional temperature / prediction limits.
- The response includes the generated content, completion status, generation duration and token counters when reported by Ollama.
- The inference adapter allows up to three minutes for local generation. A missing model is reported as an invalid request; an unreachable runtime is reported as unavailable.

Pull a model before chatting, for example:

```bash
ollama pull qwen2.5:7b
```

This first chat adapter is intentionally non-streaming. Streaming, conversation persistence, workspace authorization and prompt governance remain separate follow-up capabilities.


## Data Studio — CSV profiling and identifier masking

The first Data Studio vertical slice accepts UTF-8 CSV files up to 10 MB and profiles their structure: row and column counts, inferred column types, empty values and distinct counts. It creates a separate CSV copy with common direct identifiers masked using consistent replacement tokens.

The current heuristic recognises common identifier column names and patterns for email addresses, French phone numbers, IBAN-like values and IPv4 addresses. It deliberately does not return original sample values in the column profile.

### API

- `POST /api/v1/data/prepare` — multipart form upload using the `file` field.
- Spring Boot forwards the content to the local Python AI Engine at `/api/v1/data/prepare`.
- Configure the engine URL with `AI_ENGINE_BASE_URL` (default: `http://localhost:8001`).

### Important limitations

This is a data-minimisation and review aid, **not an anonymisation guarantee or GDPR compliance certification**. Detection can miss free-text context, indirect identifiers, unusual formats and domain-specific sensitive information. The generated copy must be reviewed before sharing, production use or model training. The uploaded file is processed in memory for the request; this increment does not persist the dataset or retain the original file.


Start the local engine with Docker Compose:

```bash
docker compose up -d ai-engine
```

The Spring Boot API uses `AI_ENGINE_BASE_URL=http://localhost:8001` by default. Override this environment variable when the engine is hosted at another local address.


## Knowledge Studio — local RAG

The first local RAG workflow supports UTF-8 `.txt` and `.md` documents up to 5 MB. The AI Engine splits each document into overlapping chunks, requests embeddings from the configured local Ollama model and stores vectors plus source text in Qdrant. Search embeds the question and retrieves the most relevant chunks. The chat endpoint gives those passages to a local Ollama generation model and returns source citations.

### Local setup

Start Qdrant and the Python engine:

```bash
docker compose up -d qdrant ai-engine
```

Pull an embedding model and a chat model into the Ollama runtime on the host:

```bash
ollama pull nomic-embed-text
ollama pull qwen2.5:7b
```

When the AI Engine runs in Docker, `OLLAMA_ENGINE_BASE_URL` defaults to `http://host.docker.internal:11434`. Override it when Ollama is hosted elsewhere.

### API

- `POST /api/v1/knowledge-bases/{knowledgeBaseId}/documents` — raw UTF-8 document body with `X-Filename` and `X-Embedding-Model` headers.
- `POST /api/v1/knowledge-bases/{knowledgeBaseId}/search` — retrieve the top passages for a question.
- `POST /api/v1/knowledge-bases/{knowledgeBaseId}/chat` — answer using retrieved passages and return citations.

The knowledge base identifier is a project UUID, so projects have separate Qdrant collections. The embedding model is part of the collection identity; use the same embedding model when indexing and querying.

RAG grounding is not a guarantee against hallucinations. Review cited passages and verify critical answers. This increment supports text and Markdown only; PDF extraction, access control, document deletion, background indexing and durable chat history are follow-up capabilities.

## Project discovery

AI Factory Local is an open-source project for building local-first AI workflows with a React and TypeScript frontend, a Java 21 Spring Boot backend and a Python AI engine. It explores private AI infrastructure, local language-model workflows, dataset preparation, retrieval-augmented generation (RAG), model evaluation and controlled on-premises AI development. Review the implemented modules and documentation for the exact capabilities currently available; roadmap items are not presented as completed features.

<!-- search-discovery-summary -->


## Evaluation Lab — compare local model responses

The Evaluation Lab runs a small, repeatable set of prompts against a selected local Ollama model and compares generated answers with reference answers.

### API

`POST /api/v1/evaluations/run`

```json
{
  "model": "qwen2.5:7b",
  "temperature": 0.2,
  "numPredict": 256,
  "cases": [
    {
      "prompt": "What is 2 + 2? Reply with only the number.",
      "referenceAnswer": "4"
    },
    {
      "prompt": "What is the capital of France? Reply with the city name only.",
      "referenceAnswer": "Paris"
    }
  ]
}
```

The response includes each generated answer, elapsed time, token counts when supplied by Ollama, exact match and token-overlap F1. The summary reports exact-match rate, mean token F1, average latency and generated-token count.

The run is deliberately bounded to five cases and executed sequentially to avoid overloading local hardware. The dashboard can export the returned report as JSON. Evaluation history is not yet persisted by the backend.

**Metric limitations:** exact match is strict after case and punctuation normalization. Token F1 measures lexical overlap; it does not measure semantic correctness, factuality, safety or usefulness. Human review remains necessary.
