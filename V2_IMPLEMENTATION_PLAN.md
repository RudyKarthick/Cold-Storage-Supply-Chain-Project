# V2 Implementation Plan

Branch: `v2-development`

Audit date: 2026-06-30

Scope: plan V2 work after the frozen `v1.0-mvp` engineering release. This document does not expand V1 claims and does not imply any feature below is already complete unless marked complete from repository evidence.

## Current Baseline

- `v1.0-mvp` is a local engineering MVP, not a production deployment.
- The repository preserves an event-driven microservice architecture with Java/Spring services, a Python/FastAPI RUL service, Kafka topics, PostgreSQL/Valkey-backed state, and a React console.
- Current V1 docs are honest about Docker/Testcontainers verification, RUL fallback behavior, and unsupported presentation claims.
- V2 should harden real model training, explainability, replay, decision-center workflows, analytics, simulator quality, RAG depth, ontology/business rules, and test coverage without removing MVP behavior.

## Existing Test Results

Fast non-Docker validation was run on 2026-06-30 from `v2-development`:

- `mvn test`: passed. Reactor build success across 15 Java modules plus parent, with 160 Surefire tests, 0 failures, 0 errors, 0 skipped.
- `(cd rul-service && ./.venv/bin/python -m pytest -q)`: passed. 7 tests passed, 6 FastAPI/Python 3.14 deprecation warnings.
- `(cd web/console && /Users/rudykarthick/.nvm/versions/node/v20.19.5/bin/node ./node_modules/typescript/bin/tsc -b && /Users/rudykarthick/.nvm/versions/node/v20.19.5/bin/node ./node_modules/vite/bin/vite.js build)`: passed. Vite emitted the existing large chunk warning.

Not run in this audit:

- `mvn verify`, Docker Compose startup, and `deploy/smoke/smoke-test.sh`. These require Docker/Testcontainers and remain V2 verification work.

## 1. Real RUL Training Pipeline

Current repository status:

- Partially implemented scaffold.
- `rul-service/training/train.py` logs a placeholder MLflow run and explicitly says to replace it with commodity-specific model training and ONNX export.
- `rul-service/src/rul_service/domain/rul_calculator.py` supports model-backed inference through `ModelPort`, deterministic fallback for unknown commodities, cold-start fallback, uncertainty bands, and irreversibility enforcement.
- `rul-service/tests` cover deterministic prediction, OOD fallback, cold-start behavior, endpoint behavior, and irreversibility.

Missing components:

- Real training data contract and dataset builder from feature vectors plus observed shelf-life outcomes.
- Per-commodity train/validation/test split.
- Model selection, calibration, and reproducible metrics.
- ONNX or equivalent artifact export.
- Model card or training report.
- Automated promotion gate.
- Drift and retraining criteria.

Proposed implementation steps:

1. Define a `training/data_contract.md` for feature-vector inputs, labels, commodity class, censoring rules, and timestamp windows.
2. Add a deterministic dataset builder that can read feature snapshots/replay files and produce training rows.
3. Replace placeholder `train.py` with commodity-specific training, validation metrics, and artifact export.
4. Add uncertainty calibration metrics, not only point-estimate error.
5. Produce a model card per promoted commodity model.
6. Keep deterministic fallback as a safety path when artifacts are unavailable.

Services/files likely affected:

- `rul-service/training/train.py`
- `rul-service/training/README.md`
- `rul-service/src/rul_service/domain/models.py`
- `rul-service/src/rul_service/domain/rul_calculator.py`
- `rul-service/src/rul_service/inference/onnx_adapter.py`
- `rul-service/pyproject.toml`
- Future training data under `rul-service/training/data/` or `deploy/replay/`

Tests required:

- Unit tests for dataset validation and label construction.
- Training smoke test using a tiny fixture dataset.
- Artifact export/load test using the existing `OnnxModelAdapter` boundary.
- Regression tests for fallback behavior when training artifacts are missing.
- Calibration tests for uncertainty band coverage on fixture data.

Documentation updates required:

- `rul-service/README.md`
- `rul-service/training/README.md`
- `KNOWN_LIMITATIONS.md`
- `RELEASE_NOTES.md` when V2 ships

## 2. MLflow Model Registry

Current repository status:

- Partially implemented adapter.
- `rul-service/src/rul_service/inference/model_registry.py` can resolve `models:/{commodity}-rul/{stage}` through MLflow and download artifacts.
- `deploy/bootstrap/mlflow-seed.sh` exists, and Docker Compose includes local MLflow infrastructure from the MVP stack.
- No proof exists that a real registered champion model is available or used in a full smoke path.

Missing components:

- Registered model naming convention and stage/alias policy.
- Automated model registration from training output.
- Champion/challenger comparison and rollback path.
- Runtime health/readiness surface that reports the active model URI/version by commodity.
- Tests with a fake/local MLflow store.

Proposed implementation steps:

1. Standardize model names, stages, aliases, and artifact layout.
2. Extend training to register candidate models and attach metrics/artifacts.
3. Add a promotion script that compares challenger metrics against the current champion.
4. Add RUL service startup or lazy-load behavior for commodity-specific champions.
5. Add `/health/model` or similar non-sensitive endpoint showing configured model availability.
6. Document fallback behavior when registry lookup fails.

Services/files likely affected:

- `rul-service/src/rul_service/inference/model_registry.py`
- `rul-service/src/rul_service/main.py`
- `rul-service/src/rul_service/config.py`
- `rul-service/training/train.py`
- `deploy/bootstrap/mlflow-seed.sh`
- `deploy/docker-compose.yml`

Tests required:

- Unit tests using monkeypatched MLflow calls.
- Integration test against a temporary local MLflow tracking directory.
- RUL service startup test with and without registry availability.
- Docker-backed smoke test proving a registered model can serve predictions.

Documentation updates required:

- `rul-service/README.md`
- `rul-service/training/README.md`
- `deploy/README.md`
- `KNOWN_LIMITATIONS.md`

## 3. Explainable AI for RUL and Risk Decisions

Current repository status:

- Partially implemented auditability, not full explainability.
- RUL responses include a replayable feature snapshot, uncertainty bounds, confidence, flags, and model version.
- Risk decisions are rule-based in `risk-service/src/main/java/com/cco/risk/domain/service/RiskEvaluator.java`, using RUL thresholds, uncertainty widening, breach counters, and recovery counters.
- Agent decisions include guardrail outcomes, source, confidence, reason, and persisted decision ledger details.

Missing components:

- Feature attribution for trained RUL predictions.
- Explicit risk explanation payload that states which threshold/counter caused a transition.
- Operator-facing explanation UI for RUL/risk decisions.
- Stable event schema fields for explanations in shared event DTOs.
- Tests that explanations remain consistent with decision logic.

Proposed implementation steps:

1. Add an `explanations` field to RUL response/event models with top contributing features and fallback explanations.
2. Add risk-transition explanation objects for threshold, band width, counter state, and recovery path.
3. Persist explanation snapshots with audit lineage and BFF detail views.
4. Display concise explanation panels in container detail and decision-center views.
5. Keep explanations deterministic for fallback/rule paths; do not invent model attributions before a real model exists.

Services/files likely affected:

- `rul-service/src/rul_service/api/schemas.py`
- `rul-service/src/rul_service/domain/models.py`
- `libs/cco-events/src/main/java/com/cco/events/rul/RulPrediction.java`
- `risk-service/src/main/java/com/cco/risk/domain/model/RiskTransition.java`
- `risk-service/src/main/java/com/cco/risk/domain/service/RiskEvaluator.java`
- `audit-service`
- `console-bff`
- `web/console`

Tests required:

- RUL explanation serialization tests.
- Risk explanation unit tests for critical, warning, uncertainty, and recovery paths.
- Event compatibility tests.
- BFF projection tests.
- Console rendering tests once console test tooling exists.

Documentation updates required:

- `rul-service/README.md`
- `risk-service/README.md`
- `libs/cco-events/README.md`
- `web/console/README.md`

## 4. Fleet-Wide Decision Center

Current repository status:

- Partially implemented.
- `agent-service` persists a decision ledger and publishes `agent.decisions.log`.
- `agent-service` now exposes read-only `GET /agent/decisions` with pagination and basic filters over the existing ledger.
- `console-bff` now forwards `GET /api/bff/agent/decisions`.
- `web/console/src/pages/AgentDecisionsPage.tsx` now renders a read-only decision-center table from the BFF endpoint.

Missing components:

- Detail view or expandable row with full guardrail/action JSON.
- Search/filtering beyond existing ledger fields, such as risk level and guardrail-specific filters.
- Audit lineage link from decision to risk/RUL/telemetry inputs.
- Approval lifecycle status beyond a pending list.

Proposed implementation steps:

1. Add a low-risk expandable row or detail panel for proposed action and guardrail JSON.
2. Link each decision to available audit lineage and container detail.
3. Add filters for fields that become available through future lineage joins.
4. Add approval lifecycle status once it is persisted beyond the pending queue.
5. Keep approval commands unchanged.

Services/files likely affected:

- `agent-service/src/main/java/com/cco/agent/api`
- `agent-service/src/main/java/com/cco/agent/persistence/postgres`
- `console-bff/src/main/java/com/cco/bff/api/AgentController.java`
- `console-bff/src/main/java/com/cco/bff/clients`
- `web/console/src/pages/AgentDecisionsPage.tsx`
- `web/console/src/api/client.ts`
- `web/console/src/api/types.ts`

Tests required:

- Additional agent API/controller tests around invalid filters and date bounds.
- Additional BFF tests for date/source/status query forwarding if needed.
- Console component tests when test framework is added.
- Docker smoke assertion that a decision appears in the decision center after risk transition.

Documentation updates required:

- `agent-service/README.md`
- `console-bff/README.md`
- `web/console/README.md`
- Root `README.md` if the operator workflow changes.

## 5. Incident Replay

Current repository status:

- First minimal runtime slice implemented.
- Audit service stores hash-chained events and exposes verification/lineage APIs.
- Smoke scripts publish a synthetic event through the Watch -> Warn -> Act path.
- `deploy/replay/README.md` defines the proposed scenario format, metadata, MQTT entrypoint, replay ID strategy, first scenario, tests, and affected files.
- `deploy/replay/scenarios/temp-excursion-basic.json` provides the first file-driven scenario.
- `deploy/replay/replay_runner.py` validates the scenario and publishes core telemetry through MQTT, with a dry-run mode for non-Docker verification.
- Replay service, scenario catalog beyond the first fixture, replay UI, persisted run results, Docker-backed replay smoke proof, and audit comparison are not implemented.

Missing components:

- Broader parser/validator coverage as scenario format evolves.
- Controlled timing hardening and Compose integration for the replay runner.
- Replay run result files and correlation strategy.
- Replay metadata and run IDs propagated through events; schema change is deferred pending a separate proposal.
- UI for selecting and inspecting replay runs.
- Audit comparison between original and replayed decisions.

Proposed implementation steps:

1. Store replay run metadata and output under a run directory keyed by `replayRunId`.
2. Add Compose-aware runner mode or wrapper that can publish through the local Docker MQTT broker consistently.
3. Add Docker-backed verification for `temp-excursion-basic`.
4. Add replay run identifiers to event metadata only after a separate event-schema proposal is accepted.
5. Add fixture scenarios later: normal transit, telemetry loss, OOD commodity, and human approval.
6. Add an audit query or BFF view to compare replay output to expected transitions after replay identity is traceable.

Services/files likely affected:

- `deploy/replay/`
- `deploy/smoke/smoke-test.sh`
- `deploy/bootstrap/seed-data.sh`
- `telemetry-ingestion-service`
- `mqtt-kafka-bridge`
- `audit-service`
- `console-bff`
- `web/console`
- `libs/cco-events` if replay metadata becomes part of event contracts

Tests required:

- Additional replay parser unit tests as the schema evolves.
- Additional replay runner dry-run tests for future scenario variants.
- MQTT topic-template rendering tests for future templates.
- Scenario metadata validation tests for run-output files.
- Docker-backed replay smoke test.
- Audit lineage regression test for replay IDs.
- Golden-file checks for expected incident outcomes.

Documentation updates required:

- `deploy/README.md`
- `KNOWN_LIMITATIONS.md`
- Root `README.md`
- New `deploy/replay/README.md`

## 6. Analytics Dashboard

Current repository status:

- Mostly missing as an operator feature.
- Services expose Micrometer/Prometheus dependencies and common observability configuration.
- `deploy/observability/prometheus.yml` exists.
- React console focuses on fleet map, alerts, approvals, and kill switch; there is no analytics dashboard page.

Missing components:

- Aggregated analytics API for risk counts, incident trends, SLA/latency, quarantine counts, RUL distribution, and agent outcomes.
- Time-windowed read model or query layer.
- Console dashboard page with trend cards/charts.
- Grafana dashboards or equivalent ops dashboards.

Proposed implementation steps:

1. Decide whether analytics belongs in `console-bff` read models, a new analytics service, or Prometheus/Grafana only.
2. Start with BFF-backed operational KPIs for the existing console.
3. Add read model queries from risk, alerts, agent decisions, telemetry quarantine, and audit.
4. Add charts for current fleet risk distribution, top problematic lanes/commodities, and agent action outcomes.
5. Add Prometheus/Grafana dashboards for service health separately from business analytics.

Services/files likely affected:

- `console-bff`
- `web/console`
- `risk-service`
- `notification-service`
- `agent-service`
- `telemetry-ingestion-service`
- `deploy/observability`

Tests required:

- BFF aggregation unit tests.
- Repository/query tests for time-windowed metrics.
- Console TypeScript/build check.
- Console chart rendering tests once test tooling exists.
- Docker smoke check for dashboard data after incident replay.

Documentation updates required:

- `console-bff/README.md`
- `web/console/README.md`
- `deploy/observability/README.md` if added
- Root `README.md`

## 7. Improved Telemetry Simulator

Current repository status:

- Partially represented by smoke/bootstrap scripts, but not a full simulator.
- `deploy/smoke/smoke-test.sh` and seed data generate a narrow synthetic path.
- Telemetry ingestion tests include static fixtures for valid readings, impossible values, and out-of-order bursts.

Missing components:

- Configurable multi-container simulator.
- Scenario definitions for lanes, carriers, devices, commodities, door events, battery, humidity, missing packets, duplicated messages, clock skew, and telemetry loss.
- Realistic coordinate progression for map/BFF.
- Replayable seeds and deterministic output.
- Load generation for baseline throughput.

Proposed implementation steps:

1. Create a simulator package or script under `deploy/simulator/` with deterministic scenario configs.
2. Publish through MQTT topics to exercise the same bridge as real devices.
3. Add scenario fixtures for normal, excursion, missing data, duplicated MQTT IDs, and sequence gaps.
4. Include coordinates and lane metadata for the console map.
5. Add a load profile that can be used for local performance baselines without claiming production scale.

Services/files likely affected:

- `deploy/simulator/`
- `mqtt-kafka-bridge`
- `telemetry-ingestion-service`
- `device-registry-service`
- `console-bff`
- `web/console`
- `deploy/docker-compose.yml`

Tests required:

- Simulator config validation tests.
- Golden-output tests for deterministic scenarios.
- MQTT bridge duplicate/reconnect regression tests.
- Ingestion validation tests for generated edge cases.
- Docker-backed end-to-end simulator smoke test.

Documentation updates required:

- `deploy/README.md`
- New `deploy/simulator/README.md`
- `telemetry-ingestion-service/README.md`
- `mqtt-kafka-bridge/README.md` if present or added

## 8. Improved RAG / AI Copilot

Current repository status:

- Partially implemented.
- `knowledge-service` has ingestion, deterministic chunking, pgvector-backed retrieval, keyword fallback, hybrid ranking, Ollama adapters, and a grounded copilot endpoint.
- `agent-service` retrieves grounding context from `knowledge-service` and wraps untrusted text through prompt-injection boundaries.
- Tests cover chunking, retrieval fallback, hybrid ranking, copilot trust boundary, and Docker-backed pgvector integration when Docker is available.

Missing components:

- Richer document corpus and ingestion workflow.
- Retrieval quality evaluation set.
- Source freshness/versioning and admin re-index flow.
- Better copilot answer validation, refusal behavior, and citation checks.
- Operator-facing copilot UI in the console.
- Production resilience around Ollama or selected model provider.

Proposed implementation steps:

1. Add a curated V2 knowledge corpus with source metadata and owners.
2. Build an offline retrieval evaluation fixture with expected relevant chunks.
3. Add re-ingest/re-index workflows with idempotency and source versioning.
4. Add copilot response checks for citations, insufficient context, and unsafe instructions.
5. Add a console copilot page or side panel only after API behavior is verified.
6. Add timeout/circuit-breaker policy around LLM and embedding calls.

Services/files likely affected:

- `knowledge-service`
- `knowledge-service/src/main/resources/seed`
- `agent-service/src/main/java/com/cco/agent/grounding`
- `web/console`
- `console-bff` if the UI accesses copilot through BFF
- `deploy/bootstrap/ollama-pull.sh`

Tests required:

- Retrieval evaluation tests using fixed corpus/questions.
- Prompt-injection and citation enforcement tests.
- Re-index/idempotency tests.
- BFF/console tests for copilot UI if added.
- Docker-backed pgvector tests.

Documentation updates required:

- `knowledge-service/README.md`
- `agent-service/README.md`
- `web/console/README.md`
- Root `README.md`

## 9. Expanded Ontology and Business Rules

Current repository status:

- Partially implemented.
- `ontology-service` supports containers, batches, carriers, sensors, temporal relations, config-driven thermal profiles, as-of graph lookup, carrier reassignment, container reuse, and tightest mixed-load tolerance.
- `feature-service` has an ontology tolerance adapter boundary, but tests use `FakeToleranceLookup`.
- Some comments still identify future expansion points such as richer validation and canonical ontology joins.

Missing components:

- Expanded commodity taxonomy and temperature/humidity rules.
- Lane/corridor, facility, dock, carrier SLA, and customer priority entities.
- Business-rule APIs for action eligibility and escalation policy.
- Production-quality ontology join coverage in feature service.
- Rule versioning and effective-date behavior beyond current thermal profiles.

Proposed implementation steps:

1. Extend ontology schema with lane/facility/customer priority only after confirming V2 workflows need them.
2. Expand `thermal-profiles.yml` with V2 commodities and humidity targets.
3. Move humidity target from fixed feature-service logic into ontology-derived profiles.
4. Add business-rule service methods for action eligibility and escalation policy.
5. Wire feature-service integration tests against real ontology-service/Testcontainers.
6. Keep rule changes versioned and auditable.

Services/files likely affected:

- `ontology-service`
- `ontology-service/src/main/resources/thermal-profiles.yml`
- `feature-service/src/main/java/com/cco/feature/integration/ontology/OntologyToleranceAdapter.java`
- `feature-service/src/main/java/com/cco/feature/domain/service/FeatureComputation.java`
- `risk-service`
- `agent-service`
- `libs/cco-events` if new rule context becomes event payload

Tests required:

- Ontology unit tests for new rule resolution.
- Migration/integration tests for new schema.
- Feature-service tests proving humidity and tolerance come from ontology.
- Risk/agent tests for business-rule edge cases.
- Backward compatibility tests for existing V1 commodities.

Documentation updates required:

- `ontology-service/README.md`
- `feature-service/README.md`
- `risk-service/README.md`
- `agent-service/README.md`
- Root `README.md`

## 10. Comprehensive Testing

Current repository status:

- Partially implemented.
- `mvn test`, RUL pytest, and frontend build pass locally.
- Many service-level unit tests exist.
- Docker/Testcontainers integration tests exist but are not part of the fast non-Docker proof in this audit.
- Frontend has TypeScript/build validation, but no dedicated component or e2e test suite was observed.
- Schema-registry compatibility is explicitly not comprehensive.

Missing components:

- Reliable Docker-backed `mvn verify` evidence on V2 branch.
- Full Compose smoke evidence.
- Test report automation separating non-Docker and Docker-required checks.
- Frontend component/e2e tests.
- Contract tests for event schemas and BFF APIs.
- Performance and replay regression baselines.

Proposed implementation steps:

1. Add a documented `make test-fast` or script equivalent for non-Docker checks.
2. Add a documented `make test-docker` or CI job for `mvn verify` plus smoke tests.
3. Add schema/event compatibility tests for `libs/cco-events` and Kafka payloads.
4. Add Playwright or Vitest coverage for core console workflows.
5. Add replay-based golden tests after the incident replay runner exists.
6. Keep placeholder tests out of release claims; mark Docker-required tests clearly.

Services/files likely affected:

- Root `pom.xml`
- `Jenkinsfile`
- `deploy/ci`
- `deploy/smoke`
- `libs/cco-events`
- `web/console`
- Service-specific integration test packages

Tests required:

- The test work itself should produce fast, Docker-backed, contract, frontend, and replay test lanes.
- CI should publish counts and clearly identify skipped/blocked Docker tests.

Documentation updates required:

- Root `README.md`
- `deploy/ci/README.md`
- `KNOWN_LIMITATIONS.md`
- `RELEASE_NOTES.md` for V2

## Recommended Safest First Engineering Feature

Implement the fleet-wide decision center first.

Reasoning:

- It builds on already implemented and tested MVP behavior: agent decision ledger persistence, `agent.decisions.log`, approval commands, BFF forwarding, and an existing console placeholder.
- It does not require inventing training data, changing model behavior, or changing telemetry semantics.
- It makes the system more honest and useful for operators by exposing decisions that are already produced.
- The blast radius is contained to query APIs, BFF forwarding, and console rendering.
- It creates a natural surface for later explainability, replay, and analytics work.

Suggested first task:

Add `GET /agent/decisions` in `agent-service` with pagination and filters, then expose it through `console-bff` and replace the console placeholder with a real read-only list. Do not change decision generation behavior in this first task.

## Sequencing Recommendation

1. Fleet-wide decision center.
2. Incident replay and improved telemetry simulator.
3. Explainability payloads for existing rule/fallback decisions.
4. Real RUL training pipeline plus MLflow registry promotion.
5. Analytics dashboard using decision/replay/risk data.
6. Improved RAG/copilot quality and UI.
7. Expanded ontology/business rules.
8. Comprehensive Docker/contract/frontend/performance test lanes.

This sequence keeps early V2 work close to existing, verifiable behavior before moving into higher-risk model and AI capability claims.
