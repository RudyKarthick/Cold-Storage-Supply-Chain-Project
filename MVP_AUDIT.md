# MVP Audit: v1.0-mvp

Audit date: June 30, 2026

Compared against:

- `cold_chain_optimizer_SRS.pdf`
- `cold_chain_optimizer_MVP_overview.pdf`
- `Cold_Chain_Optimizer_Architecture.pdf`
- `Cold_Chain_Optimizer.pptx`
- repository source, tests, and deployment files

## Completed MVP Features

The following are complete enough for a defensible local V1 MVP and are supported by repository source and/or tests.

- MQTT bridge: topic parsing, duplicate suppression, MQTT-to-Kafka publishing, and bridge integration test.
- Telemetry ingestion: schema-like boundary validation, unit canonicalization, physical plausibility checks, deduplication, quarantine routing, sequence-gap metrics/logs, raw archive, reading persistence, and replay endpoint boundary.
- Ontology: as-of container graph lookup, reefer reuse semantics, carrier reassignment read semantics, seeded thermal profiles, mixed-load tightest tolerance, and sensor placement in graph responses.
- Feature engineering: Kafka Streams topology, cumulative thermal-dose features, excursions, rolling temperature stats, humidity deviation, door-open count, time-in-transit, out-of-order handling, and irreversibility behavior.
- RUL service: FastAPI prediction endpoint, point estimate with uncertainty band, feature snapshot, deterministic model adapter for local MVP, cold-start fallback, OOD fallback, and irreversibility guard.
- Risk service: RUL/device-alert fusion, hysteresis/debounce, uncertainty-aware warning threshold, telemetry-lost critical escalation, state persistence, transition publishing, and idempotency.
- Device registry: last-known shadow updates, liveness watchdog, telemetry-lost alerts, low-battery alerting, frozen-sensor domain state, basic device persistence, and calibration record persistence.
- Agent service: kill switch, prompt-injection boundary, knowledge grounding adapter, deterministic fallback, HITL gate, allow-list, loop breaker, decision ledger, approval endpoint, and action proposal publishing.
- TMS integration: server-side validation, idempotency ledger, expedite and rollback client calls, webhook ingestion, action outcome persistence, and executed-action publishing.
- Notification service: cold-chain alerts, carrier notifications through configured channels, alert acknowledge/snooze lifecycle, idempotency, and delivery receipts.
- Audit service: hash-chain generation, tamper verification, event ingestion, and lineage query surface.
- Knowledge service: document ingestion, chunking, pgvector storage, hybrid retrieval, trust-boundary copilot behavior, and `/ask` endpoint.
- API Gateway/BFF: authenticated routing, correlation ID handling, fleet aggregation, container detail, alert command pass-through, agent approval pass-through, and kill-switch pass-through.
- Web console: Keycloak login, fleet risk map, container detail panel, alert queue, acknowledge/snooze, pending approvals, approve/reject, and kill-switch UI.
- Local deployment: Docker Compose wiring for core infrastructure, app services, topic init, seed data, TMS stub, observability, and smoke-test script.

## Partially Completed MVP Features

- RUL model training and model promotion: serving exists, but the real commodity-specific training/export/champion path is a scaffold.
- Full-stack smoke proof: `deploy/smoke/smoke-test.sh` exists and checks the Watch -> Warn -> Act path, but it was not executed successfully in this audit because Docker was unavailable.
- Schema registry: Apicurio is part of the architecture/deploy story, but compatibility checks are not implemented across every service.
- Device security: mTLS/certificate lifecycle is represented in architecture and domain placeholders, but certificate rotation/revocation persistence and workflows are not V1-complete.
- Console map: risk UI is present, but BFF fleet responses do not yet expose real latitude/longitude; the map uses deterministic placeholder coordinates.
- Agent decision log: decisions are logged/published, but no fleet-wide BFF endpoint powers a full decision-log page.
- Observability: Actuator/Micrometer/OpenTelemetry hooks exist, but production dashboards, alert rules, and p95 latency evidence are not fully verified.
- Load/scale claims: architecture supports horizontal scaling conceptually, but no local load test evidence was produced for V1.

## Features Intentionally Deferred From V1

- Real customer telemetry integration.
- Cloud/k3s production deployment.
- Production-grade model validation and champion/challenger automation.
- Full RBAC policy depth in the console.
- Device certificate lifecycle and per-device broker ACL management.
- Carrier SMS/driver-app push.
- Customs/CBP and warehouse labor/dock feasibility integration.
- Replay-mode UI for insurance/post-mortems.
- Production outbox pattern and advanced delivery guarantees beyond MVP idempotency.

## Non-MVP Future Features

- Corridor-level multi-load optimization.
- Cost-aware dispatch slot allocation.
- Multi-tenant SaaS isolation model.
- GxP validation package for regulated pharma decisions.
- Drift monitoring and scheduled retraining automation.
- Managed-cloud deployment profile.
- Load-tested throughput/latency SLA evidence.

## Presentation Claim Validation Summary

- "Working MVP": acceptable if qualified as local engineering MVP.
- "16 microservices": not supported. Repository has 14 backend application services in compose.
- "100% integration-tested": not supported. Use "core services include integration tests; full run requires Docker."
- "9-stage smoke test": script exists and has 9 logical checks, but was not run successfully during this audit because Docker was unavailable.
- "Survives broker restarts via automatic reconnect": bridge reconnect behavior exists, but a broker-restart smoke proof was not verified in this audit.
- "Ollama LLM + RAG": supported by source, but local runtime depends on Ollama models/resources.
- Bracketed business impact numbers: correctly marked placeholders and should remain placeholders.

See [PRESENTATION_VALIDATION.md](PRESENTATION_VALIDATION.md) for exact recommended wording.

## Test Status From This Audit

- `mvn -q test`: passed; 160 Surefire tests, 0 failures, 0 errors, 0 skipped.
- `mvn -q -pl ontology-service -am test`: passed after ontology test cleanup; `TemporalGraphResolverTest` now runs 9 tests instead of being discovered with 0 tests.
- `rul-service/.venv/bin/python -m pytest -q`: passed, 7 tests.
- `web/console` build with NVM Node: passed.
- `npm run build`: failed on this machine because Homebrew Node is linked to a missing ICU library; bypassing with NVM Node works.
- `mvn -q verify`: failed before application assertions because Docker/Testcontainers could not find a valid Docker environment. Failsafe attempted `AuditChainIT` and stopped with 1 environment error.
- Placeholder/TODO tests: no remaining empty MVP test bodies were found after the ontology integration tests were implemented.

## V1 Release Classification

Safe to tag as `v1.0-mvp` only as a local engineering MVP after:

- presentation wording is corrected or accompanied by [PRESENTATION_VALIDATION.md](PRESENTATION_VALIDATION.md),
- Docker-backed integration/smoke verification is either run on a Docker host or documented as unverified,
- known limitations remain visible in release notes.
