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

- First safe training scaffold implemented.
- `rul-service/training/data_contract.md` defines the expected training row schema for feature windows plus remaining-useful-life labels.
- `rul-service/training/fixtures/synthetic_rul_training.csv` provides a tiny synthetic fixture dataset.
- `rul-service/training/train.py` validates required columns, trains a simple local linear baseline per commodity, writes JSON artifacts and metrics, and avoids Docker/MLflow for this first slice.
- Trained scaffold artifacts include model version, commodity, training timestamp, data contract
  version, training metrics, and artifact version.
- `rul-service/training/promote_model.py` maintains local champion/challenger metadata in a JSON
  registry, validates artifact compatibility, promotes challengers, and rolls back to the previous
  champion. It does not deploy or change runtime selection.
- `rul-service/src/rul_service/domain/rul_calculator.py` supports model-backed inference through `ModelPort`, deterministic fallback for unknown commodities, cold-start fallback, uncertainty bands, and irreversibility enforcement.
- `rul-service/src/rul_service/inference/baseline_artifact_loader.py` can load local JSON baseline
  artifacts behind the disabled-by-default `RUL_ENABLE_MODEL_LOADING` flag.
- `GET /model/health` reports read-only model-loading status, sanitized artifact-path presence,
  loaded commodities, failed commodity loads, deterministic fallback status, artifact/model versions,
  and optional registry metadata summary.
- `rul-service/tests` cover deterministic prediction, OOD fallback, cold-start behavior, endpoint behavior, and irreversibility.
- `rul-service/tests/unit/test_training_pipeline.py` covers dataset validation, missing required columns, baseline training smoke, and artifact output.
- `rul-service/tests/unit/test_baseline_artifact_loader.py` covers successful model load, missing
  artifact, corrupted artifact, disabled feature flag, and fallback path.
- `rul-service/tests/integration/test_model_health_endpoint.py` covers disabled loading, enabled
  loading with a valid artifact, missing artifact path, and invalid artifact fallback.

Missing components:

- Real dataset builder from feature vectors plus observed shelf-life outcomes.
- Per-commodity train/validation/test split.
- Model selection, calibration, and reproducible metrics.
- ONNX or equivalent artifact export.
- Model card or training report.
- Automated promotion gate with metric comparison; current promotion utility is manual metadata only.
- Drift and retraining criteria.
- MLflow registration and champion/challenger promotion.
- Runtime loading of promoted MLflow/ONNX artifacts. Local JSON baseline loading exists only behind
  an explicit feature flag and remains disabled by default.

Proposed implementation steps:

1. Add a deterministic dataset builder that can read feature snapshots/replay files and produce contract-compliant training rows.
2. Add train/validation/test split support and holdout metrics.
3. Add uncertainty calibration metrics, not only point-estimate error.
4. Export ONNX or equivalent artifacts only after the baseline contract stabilizes.
5. Produce a model card per promoted commodity model.
6. Register candidates in MLflow and add metric-gated champion/challenger promotion.
7. Keep deterministic fallback as a safety path when artifacts are unavailable or disabled.

Services/files likely affected:

- `rul-service/training/train.py`
- `rul-service/training/promote_model.py`
- `rul-service/training/data_contract.md`
- `rul-service/training/fixtures/synthetic_rul_training.csv`
- `rul-service/training/README.md`
- `rul-service/src/rul_service/domain/models.py`
- `rul-service/src/rul_service/domain/rul_calculator.py`
- `rul-service/src/rul_service/inference/onnx_adapter.py`
- `rul-service/src/rul_service/inference/baseline_artifact_loader.py`
- `rul-service/pyproject.toml`
- Future training data under `rul-service/training/data/` or `deploy/replay/`

Tests required:

- Additional unit tests for dataset-builder label construction once real extraction exists.
- Training smoke test using a tiny fixture dataset.
- Artifact export/load test using the existing `OnnxModelAdapter` boundary.
- Additional artifact-loader tests as artifact metadata evolves.
- Regression tests for fallback behavior when training artifacts are missing.
- Promotion policy tests once metric gates replace manual promotion.
- Additional model-health tests if registry metadata starts influencing runtime selection.
- Calibration tests for uncertainty band coverage on fixture data.

Documentation updates required:

- `rul-service/README.md`
- `rul-service/training/README.md`
- `KNOWN_LIMITATIONS.md`
- `RELEASE_NOTES.md` when V2 ships

## 2. MLflow Model Registry

Current repository status:

- First offline registry logging scaffold implemented; runtime inference is still unchanged.
- `rul-service/src/rul_service/inference/model_registry.py` can resolve `models:/{commodity}-rul/{stage}` through MLflow and download artifacts.
- `deploy/bootstrap/mlflow-seed.sh` exists, and Docker Compose includes local MLflow infrastructure from the MVP stack.
- `rul-service/training/train.py` can optionally log local scaffold parameters, per-commodity metrics,
  model JSON artifacts, aggregate metrics, and data contract version to MLflow when `--mlflow` is
  passed.
- The documented scaffold naming convention is `cold-chain-rul-<commodity>`, for example
  `cold-chain-rul-salmon`.
- Runtime local JSON artifact loading is available behind `RUL_ENABLE_MODEL_LOADING=false` by
  default. It is not MLflow registry serving and falls back gracefully when artifacts are missing or
  invalid.
- `rul-service/training/promote_model.py` provides local JSON registry metadata for current
  champion, available challengers, and promotion history. Promotion metadata is not consumed by
  runtime inference.
- `GET /model/health` provides the non-sensitive runtime status surface for local artifact loading
  and optional registry metadata summary.
- No proof exists that a real registered champion model is available or used in a full smoke path.

Missing components:

- Stage/alias policy for promoted MLflow models.
- Automated registered-model creation and version registration from training output.
- Metric-gated champion/challenger comparison and rollback path beyond the current manual local
  metadata utility.
- Registry-driven runtime selection remains future work; current runtime only uses the configured
  artifact directory and status endpoint.
- Tests with a fake/local MLflow store.
- Docker or local tracking-store proof that logged MLflow artifacts can be promoted and downloaded.

Proposed implementation steps:

1. Add explicit MLflow stage/alias policy for `cold-chain-rul-<commodity>` model names.
2. Extend training to register candidate model versions after local artifact validation.
3. Extend promotion to compare challenger metrics against the current champion before changing metadata.
4. Add RUL service startup or lazy-load behavior for commodity-specific champions.
5. Extend `/model/health` if MLflow registry artifacts become part of runtime selection.
6. Document fallback behavior when registry lookup fails.

Services/files likely affected:

- `rul-service/src/rul_service/inference/model_registry.py`
- `rul-service/src/rul_service/main.py`
- `rul-service/src/rul_service/config.py`
- `rul-service/training/train.py`
- `rul-service/training/README.md`
- `deploy/bootstrap/mlflow-seed.sh`
- `deploy/docker-compose.yml`

Tests required:

- Additional unit tests using monkeypatched MLflow calls as registration behavior expands.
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

- First deterministic explanation foundation implemented; full model attribution is still future work.
- RUL responses include a replayable feature snapshot, uncertainty bounds, confidence, flags, and model version.
- RUL predictions now include deterministic explanation metadata with a summary, triggered thresholds,
  contributing measurements, confidence source, fallback source, and rule IDs.
- Risk decisions are rule-based in `risk-service/src/main/java/com/cco/risk/domain/service/RiskEvaluator.java`, using RUL thresholds, uncertainty widening, breach counters, and recovery counters.
- Risk transitions now include deterministic explanation metadata for threshold crossings, uncertainty
  widening, hysteresis breach counters, and recovery counters.
- Agent decisions include guardrail outcomes, source, confidence, reason, and persisted decision ledger details.
- The Decision Center includes a simple expandable explanation/detail panel backed by existing ledger
  fields. It does not yet join decision rows to full upstream RUL/risk/audit lineage.

Missing components:

- Feature attribution for trained RUL predictions after a real model exists.
- Stable cross-service event-contract proposal for explanation payloads in shared `libs/cco-events` DTOs.
- Persisted risk explanation history in the risk transition table if operators need historical API access.
- Operator-facing RUL/risk lineage view that links decisions to upstream predictions, risk transitions,
  telemetry, replay runs, and audit records.
- Console rendering beyond the current expandable JSON/detail view.

Proposed implementation steps:

1. Preserve the deterministic RUL/risk explanation builders as the baseline for future model-backed explanations.
2. Add a shared event-contract proposal before relying on explanation fields across service boundaries.
3. Persist risk explanation snapshots with audit lineage and BFF detail views when an operator workflow needs historical explanation retrieval.
4. Display concise upstream RUL/risk explanation panels in container detail and decision-center views.
5. Add learned model attribution only after the real RUL training pipeline and registry are complete.

Services/files likely affected:

- `rul-service/src/rul_service/api/schemas.py`
- `rul-service/src/rul_service/domain/models.py`
- `rul-service/src/rul_service/domain/explanations.py`
- `libs/cco-events/src/main/java/com/cco/events/rul/RulPrediction.java`
- `risk-service/src/main/java/com/cco/risk/domain/model/DecisionExplanation.java`
- `risk-service/src/main/java/com/cco/risk/domain/model/RiskTransition.java`
- `risk-service/src/main/java/com/cco/risk/domain/service/RiskEvaluator.java`
- `risk-service/src/main/java/com/cco/risk/domain/service/RiskExplanationBuilder.java`
- `audit-service`
- `console-bff`
- `web/console`

Tests required:

- Additional RUL explanation serialization tests for API and Kafka payload compatibility.
- Additional risk explanation unit tests for critical, warning, uncertainty, and recovery paths as rule details evolve.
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
- Additional console component tests for filters, pagination, and approval lifecycle states.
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
- `deploy/replay/replay_runner.py` now also accepts simulator-generated telemetry JSON arrays, wraps them in memory as replay scenarios, and dry-runs them through the same MQTT payload rendering path.
- `deploy/replay/scenarios/simulator-normal-journey.json` is a small fixture generated from `deploy/simulator/simulator.py`.
- `deploy/replay/regression/` contains no-Docker golden simulator fixtures for normal journey,
  temperature excursion, and telemetry loss.
- `deploy/replay/tests/test_replay_regression.py` verifies deterministic simulator output, replay
  acceptance, dry-run MQTT payload counts, duplicate sequence-number representation, and
  out-of-order timestamp representation.
- Replay service, scenario catalog beyond the first fixture, replay UI, persisted run results, Docker-backed replay smoke proof, and audit comparison are not implemented.

Missing components:

- Broader parser/validator coverage as scenario format evolves.
- Controlled timing hardening and Compose integration for the replay runner.
- Replay run result files and correlation strategy.
- Replay metadata and run IDs propagated through events; schema change is deferred pending a separate proposal.
- UI for selecting and inspecting replay runs.
- Audit comparison between original and replayed decisions.
- Explicit carrier metadata in simulator raw JSON; replay currently uses the simulator default carrier ID when wrapping simulator arrays.

Proposed implementation steps:

1. Store replay run metadata and output under a run directory keyed by `replayRunId`.
2. Add Compose-aware runner mode or wrapper that can publish through the local Docker MQTT broker consistently.
3. Add Docker-backed verification for `temp-excursion-basic` and simulator-generated normal transit.
4. Add replay run identifiers to event metadata only after a separate event-schema proposal is accepted.
5. Add fixture scenarios later: telemetry loss, OOD commodity, and human approval.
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
- Additional replay runner dry-run tests for future scenario variants and simulator-generated fixtures.
- Additional replay regression golden fixtures as simulator scenarios expand.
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

- First read-only analytics foundation implemented.
- Services expose Micrometer/Prometheus dependencies and common observability configuration.
- `deploy/observability/prometheus.yml` exists.
- `console-bff` exposes `GET /api/bff/analytics/summary`, aggregating existing agent decision ledger
  data into total decisions, decisions by outcome, decisions by source, and human approval required
  count.
- The analytics summary includes best-effort RUL `/model/health` when available and returns `null`
  when unavailable.
- The analytics summary includes a best-effort `ontologyEnrichment` section using read-only
  ontology/business-rule lookups when decision records already contain explicit `customerId`,
  `slaPolicyId`, `laneId`/`transportLaneId`, `facilityId`, or `warehouseId` linkage fields.
- If those linkage fields are missing, ontology enrichment returns empty maps with
  `REQUIRES_DECISION_TO_ONTOLOGY_LINKAGE` rather than inventing analytics.
- `web/console` includes a read-only Analytics page backed by the BFF summary endpoint.
- The console Analytics page displays ontology enrichment cards labeled as available data, not
  available yet, or requiring future decision-to-ontology linkage.

Missing components:

- Complete historical analytics for risk counts, incident trends, SLA/latency, quarantine counts,
  RUL distribution, and replay comparisons.
- Time-windowed read model or query layer.
- Grafana dashboards or equivalent ops dashboards.
- Full pagination/window handling for decision breakdowns beyond the first fetched decision page.
- Durable decision-to-ontology linkage in the agent decision ledger or a separate analytics read
  model for customer, SLA, lane, facility, and warehouse dimensions.

Proposed implementation steps:

1. Add time-windowed read model queries from risk, alerts, agent decisions, telemetry quarantine, and audit.
2. Add charts for current fleet risk distribution, top problematic lanes/commodities, and agent action outcomes.
3. Add replay comparison metrics once replay lineage is persisted.
4. Add explicit decision-to-ontology linkage fields once upstream workflows record customer, SLA,
   lane, facility, or warehouse context.
5. Decide whether V2 needs a dedicated analytics service or whether BFF read models are enough.
6. Add Prometheus/Grafana dashboards for service health separately from business analytics.

Services/files likely affected:

- `console-bff`
- `web/console`
- `agent-service` if additional decision filters/count endpoints are needed later
- `risk-service`
- `notification-service`
- `agent-service`
- `telemetry-ingestion-service`
- `deploy/observability`

Tests required:

- BFF aggregation unit tests.
- BFF enrichment tests for available ontology metadata, unavailable ontology service, missing
  linkage fields, and existing analytics behavior.
- BFF controller tests for `GET /api/bff/analytics/summary`.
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

- First minimal simulator slice implemented under `deploy/simulator/`.
- `deploy/simulator/simulator.py` generates deterministic telemetry with `--seed`, `--scenario`, `--output-json`, `--publish-mqtt`, and `--dry-run`.
- Scenario notes exist for normal journey, temperature excursion, door-open event, telemetry loss, duplicate MQTT messages, and out-of-order messages.
- Non-Docker unit tests cover deterministic generation, duplicate events, telemetry-loss gaps, out-of-order timestamps, validation, and JSON output.
- Simulator-generated JSON can now be used as input to `deploy/replay/replay_runner.py` for dry-run replay validation.
- No-Docker replay regression fixtures pin selected simulator outputs for normal journey,
  temperature excursion, and telemetry loss.
- `deploy/smoke/smoke-test.sh` and seed data generate a narrow synthetic path.
- Telemetry ingestion tests include static fixtures for valid readings, impossible values, and out-of-order bursts.

Missing components:

- Configurable multi-container simulator.
- Richer lane/carrier/device/commodity configuration beyond one generated container stream.
- Realistic coordinate progression for map/BFF.
- Direct replay scenario file export with explicit metadata beyond the in-memory replay wrapper.
- Load generation for baseline throughput.
- Docker-backed simulator smoke proof through the full local stack.

Proposed implementation steps:

1. Add richer lane, carrier, commodity, and device profiles without changing telemetry schema.
2. Add explicit replay scenario export when metadata beyond core telemetry is needed.
3. Add Docker-backed simulator smoke proof through MQTT and the existing pipeline.
4. Include more realistic coordinate progression for the console map.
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

- Additional simulator config validation tests as profiles expand.
- Additional golden-output tests for deterministic scenarios once output is intentionally stabilized.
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
- `console-bff` exposes a read-only `POST /api/bff/copilot/ask` proxy to the existing knowledge-service `POST /ask` endpoint.
- `console-bff` accepts optional copilot context identifiers (`containerId`, `customerId`, `laneId` or
  `transportLaneId`, `facilityId`, `warehouseId`, `slaPolicyId`) and performs best-effort read-only
  ontology/business-rule lookups before calling knowledge-service.
- The current `knowledge-service` `/ask` request contract supports only `query` and `topK`, so the
  BFF does not forward structured context yet. It returns `contextEnrichment` status metadata instead.
- `web/console` includes a read-only Copilot page that submits operator questions and optional context
  IDs, then displays upstream answers, cited chunks/sources, context status, insufficient-context
  responses, and service errors.
- `web/console` explicitly labels answers without citations/sources as ungrounded and unverified so
  operators and presenters do not treat unsourced text as grounded RAG evidence.
- `docs/V2_PRESENTATION_STORYLINE.md` documents the honest V2 demo narrative, including Copilot
  grounding boundaries and recommended presentation wording.
- Tests cover chunking, retrieval fallback, hybrid ranking, copilot trust boundary, and Docker-backed pgvector integration when Docker is available.
- BFF tests cover copilot request/response pass-through, optional ontology context lookup, ontology
  unavailable behavior, and no answer substitution.

Missing components:

- Richer document corpus and ingestion workflow.
- Retrieval quality evaluation set.
- Source freshness/versioning and admin re-index flow.
- Better copilot answer validation, refusal behavior, and citation checks beyond the current
  UI-level ungrounded-answer warning.
- Explicit knowledge-service context contract if V2 wants ontology/business-rule metadata to influence
  copilot answers.
- Richer operator workflow integration beyond the first read-only Copilot page.
- Production resilience around Ollama or selected model provider.

Proposed implementation steps:

1. Add a curated V2 knowledge corpus with source metadata and owners.
2. Build an offline retrieval evaluation fixture with expected relevant chunks.
3. Add re-ingest/re-index workflows with idempotency and source versioning.
4. Add copilot response checks for citations, insufficient context, and unsafe instructions.
5. Add a structured context field to knowledge-service only after defining a safe prompt contract and
   tests for source boundaries.
6. Decide whether knowledge-service should refuse answers with no retrieved sources instead of only
   surfacing the current console warning.
7. Expand the console copilot from the first read-only page into contextual side-panel workflows once API behavior is verified.
8. Add timeout/circuit-breaker policy around LLM and embedding calls.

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
- Additional BFF/console tests for contextual copilot workflows.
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
- First V2 metadata foundation is implemented with configuration-backed facilities, warehouses, transport lanes, customers, customer priority, and SLA policies.
- `ontology-service` exposes read-only `/business-rules/...` lookup APIs for facility metadata, warehouse metadata, lane metadata, customer priority, customer SLA lookup, and SLA policy metadata.
- Unit tests cover metadata config loading, lookup behavior, invalid cross-reference configuration, and missing entity handling.
- `feature-service` has an ontology tolerance adapter boundary, but tests use `FakeToleranceLookup`.
- Some comments still identify future expansion points such as richer validation and canonical ontology joins.

Missing components:

- Expanded commodity taxonomy and temperature/humidity rules.
- Persistent/effective-dated storage for lane/corridor, facility, warehouse, customer priority, and SLA policy metadata.
- Business-rule APIs for action eligibility and escalation policy.
- Runtime consumption of customer/SLA/lane rules by feature, risk, or agent services.
- Production-quality ontology join coverage in feature service.
- Rule versioning and effective-date behavior beyond current thermal profiles.

Proposed implementation steps:

1. Keep the config-backed metadata foundation read-only until V2 workflows prove the required joins.
2. Expand `thermal-profiles.yml` with V2 commodities and humidity targets.
3. Move humidity target from fixed feature-service logic into ontology-derived profiles.
4. Add business-rule service methods for action eligibility and escalation policy.
5. Wire feature-service integration tests against real ontology-service/Testcontainers.
6. Promote metadata to persistent/effective-dated storage only when runtime consumers require versioned rules.
7. Keep rule changes versioned and auditable.

Services/files likely affected:

- `ontology-service`
- `ontology-service/src/main/resources/thermal-profiles.yml`
- `ontology-service/src/main/resources/facilities.yml`
- `ontology-service/src/main/resources/lanes.yml`
- `ontology-service/src/main/resources/customers.yml`
- `ontology-service/src/main/resources/sla-policies.yml`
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
- `scripts/test-fast.sh` provides a repeatable no-Docker fast lane from the repository root.
- The fast lane runs `mvn test`, console-bff contract tests through Maven, RUL pytest, replay
  unit/regression tests, simulator unit tests, console Vitest component tests, and the console
  TypeScript/Vite build.
- `scripts/smoke-v2-local.sh` provides a release-style no-Docker V2 local smoke workflow. It runs
  the fast lane, dry-runs the basic replay scenario, dry-runs the temperature-excursion simulator,
  and dry-runs replay of the simulator normal-journey fixture without publishing MQTT messages.
- `docs/V2_SMOKE_TEST_REPORT.md` provides a template for recording no-Docker smoke results while
  keeping Docker/Testcontainers verification status separate.
- `scripts/benchmark-v2-local.sh` provides a lightweight no-Docker benchmark workflow for local
  developer timings. It measures the fast lane, local smoke workflow, replay dry-run, simulator
  dry-run, simulator JSON generation, and console production build.
- `docs/V2_PERFORMANCE_REPORT.md` is generated by the benchmark script and explicitly labels the
  results as local no-Docker evidence, not production throughput or Docker/Testcontainers
  performance.
- `docs/V2_RELEASE_CHECKLIST.md` provides the final V2 release validation checklist covering
  branch/commit evidence, no-Docker validation, localhost mock checks, replay/simulator validation,
  RUL/model boundaries, analytics/copilot checks, contract tests, benchmark evidence, documentation
  review, known limitations, Docker status, and final release decision.
- `docs/V2_DOCKER_VERIFICATION_PLAN.md` documents the separate Docker/Testcontainers verification
  path with prerequisites, disk-space warning, build/up/verify/smoke/log/cleanup commands,
  troubleshooting, and an explicit `NOT YET RUN` status until executed.
- Many service-level unit tests exist.
- `console-bff/src/test/resources/contracts/` contains first lightweight shape contracts for
  `GET /api/bff/agent/decisions`, `GET /api/bff/analytics/summary`, and
  `POST /api/bff/copilot/ask`.
- Docker/Testcontainers integration tests exist but are not part of the fast non-Docker proof in this audit.
- Frontend has a first Vitest + React Testing Library component-test foundation for Analytics,
  Copilot, and Agent Decision Center pages. These tests mock API calls and do not require backend
  services.
- The console supports dev-only mock auth via `VITE_AUTH_MODE=mock` for no-Docker browser testing
  when Keycloak is not running. Normal Keycloak/OIDC remains the default.
- The console supports dev-only mock API data via `VITE_API_MODE=mock` for no-Docker browser
  testing when BFF services are not running. Real `/api/bff/...` calls remain the default.
- In mock API mode only, alert acknowledge/snooze, pending approval approve/reject, and kill-switch
  actions update local browser mock state so operators can validate UI interaction flows without
  backend services. This does not validate real backend write paths.
- The console supports dev-only live mock simulation via `VITE_MOCK_LIVE=true` when
  `VITE_API_MODE=mock` is also enabled. It periodically advances local frontend mock data, moves GPS
  points, changes temperature/humidity values, escalates one container from safe to warning to
  critical, creates/updates a local mock alert, appends a local mock agent decision, updates mock
  analytics counts, and shows a `Live Mock Simulation` badge. If the mock kill switch is enabled,
  the live critical transition records a blocked/halted mock decision instead of a proposed local
  action. Approving a pending mock warning approval records an `APPROVED_EXECUTED` local mock
  decision, starts corrective-action recovery, transitions the container from critical to warning to
  safe over future ticks, and resolves the associated local mock alert. This is local mock simulation
  only, not real backend streaming, persistence, or action execution.
- `docs/V2_LOCAL_DYNAMIC_MOCK_AUDIT.md` records which dynamic-localhost behaviors are feasible in
  frontend mock mode, which are only lightweight local simulation, and which still require Docker or
  must not be faked.
- Schema-registry compatibility is explicitly not comprehensive.

Missing components:

- Reliable Docker-backed `mvn verify` evidence on V2 branch.
- Full Compose smoke evidence.
- Completed `docs/V2_RELEASE_CHECKLIST.md` with current branch/commit-specific results.
- Automated population of smoke-test report results.
- Test report automation for Docker-required checks and published counts.
- Longitudinal benchmark history or CI trend capture for no-Docker workflow timings.
- Browser e2e automation for live mock simulation flows beyond deterministic component/unit tests.
- Broader frontend coverage and e2e tests.
- Broader contract tests for event schemas and non-console BFF APIs.
- Performance baselines and broader replay regression baselines.

Proposed implementation steps:

1. Keep `scripts/test-fast.sh` as the non-Docker pre-commit/release-candidate check.
2. Keep `scripts/smoke-v2-local.sh` as the no-Docker local release smoke before Docker validation.
3. Use `scripts/benchmark-v2-local.sh` for point-in-time local workflow timings when preparing V2
   checkpoints, without presenting them as production performance.
4. Fill out `docs/V2_RELEASE_CHECKLIST.md` for the exact release candidate commit before tagging.
5. Execute `docs/V2_DOCKER_VERIFICATION_PLAN.md` before claiming full-stack V2 validation.
6. Add a documented `make test-docker` or CI job for `mvn verify` plus smoke tests.
7. Add schema/event compatibility tests for `libs/cco-events` and Kafka payloads.
8. Expand Vitest coverage for console workflows and add Playwright only when backend smoke fixtures
   are stable.
9. Expand replay-based golden tests as simulator scenarios mature.
10. Keep placeholder tests out of release claims; mark Docker-required tests clearly.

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
