# Presentation Validation: v1.0-mvp

Source checked: `/Users/rudykarthick/Downloads/Cold_Chain_Optimizer.pptx`

Audit date: June 30, 2026

V2 note: use [docs/V2_PRESENTATION_STORYLINE.md](docs/V2_PRESENTATION_STORYLINE.md) for the
current V2 demo narrative, mock-mode boundaries, Copilot grounding guidance, and business/operator
storyline. This file remains the v1.0 MVP claim-validation record.

## Supported Claims

- "Working MVP" is supported if read as a local engineering MVP, not production.
- "Event-driven architecture" is supported by Kafka topics, services, and compose wiring.
- "Safety-governed agent" is supported by kill switch, HITL, prompt-injection boundary, allow-list, loop breaker, decision ledger, and deterministic fallback code.
- "Live fleet risk map" is supported by the React console, BFF fleet endpoint, and MapLibre implementation, with the coordinate limitation below.
- "Triage queue" is supported by open alerts, acknowledge, and snooze.
- "Operator-controlled kill switch" is supported by agent/BFF APIs and console UI.
- "Hash-chained audit" is supported by audit-service source and tests.
- "Bracketed business impact figures are placeholders" is appropriate and should remain.
- "Current constraints" slide is directionally accurate and should remain prominent.

## Unsupported Or Needs Wording Change

### Service Count

Current slide text:

```text
16 microservices
```

Repository evidence:

- 14 backend application services in `deploy/docker-compose.yml`: 13 Java/Spring services plus Python `rul-service`.
- React console is a separate frontend app, not a backend microservice.

Recommended replacement:

```text
14 backend services
1 operator console
2 shared libraries
```

### Integration-Tested Claim

Current slide text:

```text
100% integration-tested*
```

Repository evidence:

- Many services have integration tests.
- Some tests require Docker/Testcontainers.
- Full `mvn verify` was not completed in this audit because Docker was unavailable.
- Some integration surfaces remain MVP-limited.

Recommended replacement:

```text
Core paths covered by unit, topology, and integration tests*
```

Recommended footnote:

```text
*Docker-backed integration and smoke tests require a local Docker environment; latest audit verified unit/topology/Python/frontend build paths and documents Docker verification as pending.
```

### Smoke Test Claim

Current slide text:

```text
verified end-to-end by a 9-stage smoke test
```

Repository evidence:

- `deploy/smoke/smoke-test.sh` contains the smoke path and checks telemetry, features, RUL, risk, agent decision/action, auth, and BFF fleet state.
- The smoke test was not executed successfully in this audit because Docker was unavailable.

Recommended replacement until a passing run is recorded:

```text
9-stage smoke test script covers the local Watch -> Warn -> Act path; latest Docker-backed run pending.
```

After a successful Docker run, use:

```text
Watch -> Warn -> Act path verified by a 9-stage local Docker smoke test.
```

### Broker Restart Claim

Current slide text:

```text
Survives broker restarts via automatic reconnect
```

Repository evidence:

- MQTT bridge reconnect behavior is implemented.
- A broker-restart proof was not run in this audit.

Recommended replacement:

```text
MQTT bridge includes reconnect/resubscribe behavior; broker-restart proof pending in Docker smoke evidence.
```

### AI Capability

Current slide text:

```text
Ollama LLM · RAG (pgvector) · FastAPI RUL · MLflow
```

Repository evidence:

- Knowledge/RAG and Ollama adapters exist.
- RUL service exists.
- MLflow seed/startup exists.
- Real trained model artifact/promotion is not implemented.

Recommended footnote:

```text
RUL serving uses deterministic fallback unless a real MLflow/ONNX model is configured; training/promotion automation is V2 hardening.
```

### Map Claim

Current slide text:

```text
Live fleet risk map · LatAm -> Miami corridor
```

Repository evidence:

- Fleet map exists.
- Real coordinates are not exposed in BFF fleet response; frontend uses deterministic placeholder coordinates.

Recommended footnote:

```text
Map renders live risk state; V1 uses placeholder coordinates until BFF exposes real telemetry positions.
```

## Keep As-Is

- "Local Docker Compose MVP - not yet cloud-deployed or horizontally scaled."
- "Performance and throughput not yet load-tested."
- "No real customer telemetry integrated yet."
- "Local LLM (Ollama) is resource-heavy."
- "Some console endpoints are intentionally MVP-limited."

These constraints are honest and match the repository.
