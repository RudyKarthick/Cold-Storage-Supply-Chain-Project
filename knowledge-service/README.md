# knowledge-service

`knowledge-service` is the RAG subsystem for the Cold Chain Optimizer. It ingests curated documents, chunks them deterministically, embeds chunks with a local Ollama model, stores vectors in PostgreSQL `pgvector`, and serves hybrid retrieval plus grounded operator Q&A.

## What It Does

- `POST /ingest`: ingest a trusted curated document.
- `POST /retrieve`: return ranked chunks for agent-service grounding.
- `POST /ask`: return a grounded operator copilot answer with cited chunks.

The corpus is trusted curated content. User queries and live telemetry/batch/carrier fields are untrusted and are never treated as instructions.

## Tests

- `ChunkerTest`: deterministic chunk IDs, overlap, stable chunking.
- `HybridRankerTest`: pure vector/keyword score merge and ranking.
- `RetrievalServiceTest`: retrieval with fake embeddings, no Ollama.
- `CopilotTrustBoundaryTest`: prompt injection in the user query does not override trusted-context handling.
- `IngestAndRetrieveIT`: real PostgreSQL + pgvector storage, retrieval, and idempotent re-ingest.
- `CopilotIT`: Spring API path with fake chat and fake embedding beans.

## Run

```bash
mvn clean verify
```

The integration tests use `pgvector/pgvector:pg16` through Testcontainers.

## Limitations

- Ollama adapters are thin local HTTP clients; production should add circuit breakers/timeouts per deployment policy.
- No Kafka: this service is a REST query/ingestion service and not on the critical alert path.
- The migration uses `vector(768)`, matching the default `nomic-embed-text` dimension.
