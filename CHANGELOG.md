# Changelog

## v3-development - Unreleased

### Added

- V3 Phase 2A knowledge graph and business domain model design at `docs/V3_PHASE_2A_DOMAIN_MODEL.md`, covering core operational entities, relationships, Decision Context proposal, future read-only query patterns, sequencing, and implementation boundaries.
- V3 Phase 2B fictional read-only domain fixtures under `docs/fixtures/v3/` for customers, shipments, commodities, SLA policies, lanes, facilities, warehouses, carriers, operators, incidents, and replay-run linkage.
- V3 Phase 2B fixture validation and usage documentation at `docs/V3_PHASE_2B_DOMAIN_FIXTURES.md`.
- V3 Phase 2C graph query design at `docs/V3_PHASE_2C_GRAPH_QUERY_DESIGN.md`, defining read-only query capabilities, proposed API shapes, internal node/edge modeling, fixture metadata, migration path, and graph database deferral criteria.
- V3 Phase 2D ontology-service fixture validation module and tests for required fields, unique IDs, missing references, invalid relationships, orphan entities, incident linkage, and replay linkage.
- V3 Phase 2D validation documentation at `docs/V3_PHASE_2D_FIXTURE_VALIDATION.md`.
- V3 Phase 2E ontology-service in-memory domain graph loader foundation with safe fixture lookup and internal shipment, customer-impact, incident-timeline, and replay-linked context assembly.
- V3 Phase 2E read-only loader documentation at `docs/V3_PHASE_2E_READ_ONLY_DOMAIN_LOADER.md`.
- V3 Phase 2F read-only ontology-service domain query APIs for fixture-backed shipment context, customer impact, incident timeline, and replay-linked incident context.
- V3 Phase 2F domain query API documentation at `docs/V3_PHASE_2F_DOMAIN_QUERY_APIS.md`.
- V3 Phase 2G read-only console-bff proxy endpoints for fixture-backed V3 shipment context, customer impact, incident timeline, and replay-linked incident context.
- V3 Phase 2G BFF domain context proxy documentation at `docs/V3_PHASE_2G_BFF_DOMAIN_CONTEXT_PROXY.md`.
- V3 Phase 2H read-only React console `V3 Context` page for fixture-backed shipment context, customer impact, incident timeline, and replay-linked incident context.
- V3 Phase 2H domain context UI documentation at `docs/V3_PHASE_2H_DOMAIN_CONTEXT_UI.md`.
- V3 Phase 2I read-only Agent Decision Center business-context panel for decisions that already expose explicit fixture-backed domain linkage IDs.
- V3 Phase 2I decision context enrichment documentation at `docs/V3_PHASE_2I_DECISION_CONTEXT_ENRICHMENT.md`.
- V3 Phase 2J read-only Analytics domain-context enrichment for fixture-backed customer impact, shipment/SLA, incident timeline, and replay-linked summaries when explicit analytics linkage IDs exist.
- V3 Phase 2J analytics domain enrichment documentation at `docs/V3_PHASE_2J_ANALYTICS_DOMAIN_ENRICHMENT.md`.
- V3 Phase 2K read-only Copilot domain-context display for optional fixture-backed shipment, customer, incident, and replay IDs.
- V3 Phase 2K Copilot domain context documentation at `docs/V3_PHASE_2K_COPILOT_DOMAIN_CONTEXT.md`.
- V3 Phase 2 completion report and validation checklist at `docs/V3_PHASE_2_COMPLETION_REPORT.md` and `docs/V3_PHASE_2_VALIDATION_CHECKLIST.md`.
- V3 Phase 3A Predictive Intelligence strategy at `docs/V3_PHASE_3A_PREDICTIVE_INTELLIGENCE.md`, defining future prediction use cases, contracts, explainability, degraded-mode behavior, metrics, risks, and roadmap without implementing models.
- V3 Phase 3B historical prediction data contract at `docs/V3_PHASE_3B_HISTORICAL_PREDICTION_DATA_CONTRACT.md`, defining future telemetry features, risk/alert/decision/approval/incident/replay/domain inputs, labels, freshness, feature windows, leakage controls, synthetic fixture strategy, validation rules, and training/inference boundaries.
- V3 Phase 3C synthetic prediction fixtures under `docs/fixtures/v3/prediction/`, with fictional Miami-Dade reference datasets for telemetry windows, risk transitions, alerts, decisions, approvals, incidents, replay runs, domain linkage, and prediction labels.
- V3 Phase 3C synthetic prediction fixture documentation at `docs/V3_PHASE_3C_SYNTHETIC_PREDICTION_FIXTURES.md`.
- V3 Phase 3D prediction fixture validation tooling at `scripts/validate_v3_prediction_fixtures.py` with broken-fixture unittest coverage in `scripts/test_v3_prediction_fixture_validation.py`.
- V3 Phase 3D prediction fixture validation documentation at `docs/V3_PHASE_3D_PREDICTION_FIXTURE_VALIDATION.md`.
- V3 Phase 3E offline baseline prediction trainer at `scripts/train_v3_prediction_baseline.py`, producing `metrics.json`, `baseline_model.json`, and `feature_summary.json` from validated synthetic fixtures.
- V3 Phase 3E baseline trainer unittest coverage at `scripts/test_v3_prediction_baseline.py`.
- V3 Phase 3E baseline trainer documentation at `docs/V3_PHASE_3E_BASELINE_PREDICTION_TRAINER.md`.
- V3 Phase 3F prediction artifact validator at `scripts/validate_v3_prediction_artifacts.py`.
- V3 Phase 3F local promotion metadata CLI at `scripts/promote_v3_prediction_baseline.py` for validate, promote, and rollback workflows.
- V3 Phase 3F artifact validation and promotion unittest coverage at `scripts/test_v3_prediction_artifact_validation.py` and `scripts/test_v3_prediction_promotion.py`.
- V3 Phase 3F prediction artifact promotion documentation at `docs/V3_PHASE_3F_PREDICTION_ARTIFACT_PROMOTION.md`.
- V3 Phase 3G disabled-by-default RUL-service prediction scaffold health endpoint at `GET /v3/predictions/health`.
- V3 Phase 3G runtime scaffold documentation at `docs/V3_PHASE_3G_RUNTIME_PREDICTION_SCAFFOLD.md`.
- V3 Phase 3H deterministic feature engineering module at `rul-service/src/rul_service/domain/v3_feature_engineering.py`.
- V3 Phase 3H feature calculator unit tests at `rul-service/tests/unit/test_v3_feature_engineering.py`.
- V3 Phase 3H feature engineering documentation at `docs/V3_PHASE_3H_FEATURE_ENGINEERING.md`.
- V3 Phase 3I disabled-by-default prediction inference endpoint at `POST /v3/predictions/infer`.
- V3 Phase 3I prediction inference API documentation at `docs/V3_PHASE_3I_PREDICTION_INFERENCE_API.md`.
- V3 Phase 3J deterministic prediction explanation metadata for each `/v3/predictions/infer` target.
- V3 Phase 3J prediction explainability documentation at `docs/V3_PHASE_3J_PREDICTION_EXPLAINABILITY.md`.
- V3 Phase 3K console-bff proxy endpoint at `POST /api/bff/v3/predictions/infer`.
- V3 Phase 3K React console `V3 Predictions` page with editable feature payload, synthetic/reference prediction output, and deterministic explanation display.
- V3 Phase 3K prediction BFF/UI documentation at `docs/V3_PHASE_3K_PREDICTION_BFF_UI.md`.
- V3 Phase 3L offline prediction replay validation script at `scripts/evaluate_v3_prediction_baseline.py`.
- V3 Phase 3L prediction replay validation tests at `scripts/test_v3_prediction_replay_validation.py`.
- V3 Phase 3L prediction replay validation documentation at `docs/V3_PHASE_3L_PREDICTION_REPLAY_VALIDATION.md`.
- V3 Phase 3M prediction governance report generator at `scripts/generate_v3_prediction_governance_report.py`.
- V3 Phase 3M prediction governance report tests at `scripts/test_v3_prediction_governance_report.py`.
- V3 Phase 3M prediction governance report documentation at `docs/V3_PHASE_3M_PREDICTION_GOVERNANCE_REPORT.md`.
- V3 Phase 3 completion report and validation checklist at `docs/V3_PHASE_3_COMPLETION_REPORT.md` and `docs/V3_PHASE_3_VALIDATION_CHECKLIST.md`.
- V3 Phase 4A decision intelligence planning document at `docs/V3_PHASE_4A_DECISION_INTELLIGENCE_PLAN.md`.
- V3 Phase 4B internal advisory decision intelligence foundation in `agent-service`, including decision context, recommendation option, ranking, deterministic scoring, and explanation models.
- V3 Phase 4B decision intelligence foundation tests in `agent-service`.
- V3 Phase 4B decision intelligence foundation documentation at `docs/V3_PHASE_4B_DECISION_INTELLIGENCE_FOUNDATION.md`.
- V3 Phase 4C internal business policy governance layer in `agent-service`, including business policy models, policy evaluator, qualitative cost/impact estimator, policy-aware advisory scoring, and governance explanations.
- V3 Phase 4C business policy governance tests in `agent-service`.
- V3 Phase 4C business policies and governance documentation at `docs/V3_PHASE_4C_BUSINESS_POLICIES_GOVERNANCE.md`.
- V3 Phase 4D advisory recommendation endpoint at `POST /v3/decision-intelligence/recommendations` in `agent-service`.
- V3 Phase 4D BFF proxy endpoint at `POST /api/bff/v3/decision-intelligence/recommendations`.
- V3 Phase 4D React console `V3 Recommendations` page with editable decision context, ranked advisory cards, policy factors, HITL/guardrail status, cost/impact estimates, explanations, and non-execution warnings.
- V3 Phase 4D advisory recommendation API/UI documentation at `docs/V3_PHASE_4D_ADVISORY_RECOMMENDATION_API_UI.md`.
- V3 Phase 4E Decision Center advisory comparison panel for current decision versus attached advisory recommendation metadata.
- V3 Phase 4E advisory-only analytics metrics for recommendation frequency, categories, policy usage, HITL frequency, guardrail blocks, and confidence distribution.
- V3 Phase 4E replay dry-run advisory comparison output via `deploy/replay/replay_runner.py --advisory-comparison`.
- V3 Phase 4E advisory audit-separation metadata in the agent-service recommendation response.
- V3 Phase 4E runtime advisory integration documentation at `docs/V3_PHASE_4E_RUNTIME_ADVISORY_INTEGRATION.md`.
- V3 Phase 4 completion report and validation checklist at `docs/V3_PHASE_4_COMPLETION_REPORT.md` and `docs/V3_PHASE_4_VALIDATION_CHECKLIST.md`.
- V3 Phase 5A Digital Twin architecture plan at `docs/V3_PHASE_5A_DIGITAL_TWIN_PLAN.md`, defining current-state twin, replay twin, future-state simulation, data contracts, API/UI proposals, risk boundaries, and Phase 5B+ sequencing without runtime behavior changes.
- V3 Phase 5B Digital Twin data model and fictional fixture foundation at `docs/V3_PHASE_5B_DIGITAL_TWIN_DATA_MODEL.md` and `docs/fixtures/v3/digital-twin/`, covering current-state, replay, future-state, normal route, delayed route, critical recovery, and hurricane disruption examples with `fixtureBacked=true` and `productionData=false`.
- V3 Phase 5C Digital Twin fixture validator, in-memory ontology-service loader, read-only ontology-service APIs, console-bff proxy endpoints, and documentation at `docs/V3_PHASE_5C_DIGITAL_TWIN_VALIDATION_LOADER_API.md`.
- V3 Phase 5D React console `V3 Digital Twin` page for read-only shipment twin, lane, timeline, and replay snapshot context with visual timeline markers and fixture-backed/non-production metadata.
- V3 Phase 5D Digital Twin UI documentation at `docs/V3_PHASE_5D_DIGITAL_TWIN_UI.md`.
- V3 Phase 5 completion report and validation checklist at `docs/V3_PHASE_5_COMPLETION_REPORT.md` and `docs/V3_PHASE_5_VALIDATION_CHECKLIST.md`.
- V3 Phase 6A internal console-bff Copilot Context Intelligence Engine for rule-based intent classification, context bundles, missing-context reporting, fixture metadata propagation, coverage scoring, and grounding-readiness signals.
- V3 Phase 6A context intelligence documentation at `docs/V3_PHASE_6A_CONTEXT_INTELLIGENCE_ENGINE.md`.
- V3 Phase 6B Copilot runtime context integration, adding context metadata to `POST /api/bff/copilot/ask` responses and an `Operational Context` panel in the React console.
- V3 Phase 6B runtime context integration documentation at `docs/V3_PHASE_6B_COPILOT_RUNTIME_CONTEXT_INTEGRATION.md`.
- V3 Phase 6C deterministic Operational Brief composer in console-bff, adding evidence-linked `operationalBrief` response fields to `POST /api/bff/copilot/ask` without changing knowledge-service answer generation or grounded/ungrounded behavior.
- V3 Phase 6C React console `Operational Brief` panel and mock API support for no-Docker Copilot testing.
- V3 Phase 6C operational brief documentation at `docs/V3_PHASE_6C_GROUNDED_OPERATIONAL_BRIEFS.md`.
- V3 Phase 6D Copilot 2.0 completion report and validation checklist at `docs/V3_PHASE_6_COMPLETION_REPORT.md` and `docs/V3_PHASE_6_VALIDATION_CHECKLIST.md`.
- Fictional V3 warehouse fixture rows needed to resolve Digital Twin facility references.

### Changed

- Tightened Copilot mock-mode correctness so no-ID and invalid-ID requests no longer receive fake full context, READY grounding, or default fixture evidence; mock coverage, missing context, grounding, and Operational Brief evidence now reflect only supplied and resolved local fixture IDs.
- Updated V3 architecture, implementation plan, and feature matrix documentation to reference the Phase 2A domain model and keep knowledge-graph work scoped as read-only planning before implementation.
- Updated V3 planning documentation to keep Phase 2B fixtures outside runtime service resources until a future read-only loader and validation boundary are designed.
- Updated V3 planning documentation to recommend ontology-service plus validated in-memory YAML loading as the first graph-query implementation path, while deferring Neo4j or another production graph database until justified.
- Updated V3 planning documentation to mark Phase 2D as test-only fixture integrity work with no runtime graph queries or REST endpoints.
- Updated V3 planning documentation to mark Phase 2E as internal graph/context assembly only, with REST query APIs deferred to a later phase.
- Updated V3 planning documentation to mark Phase 2F APIs as fixture-backed reference endpoints with explicit non-production metadata and no mutation behavior.
- Updated console-bff documentation to describe the V3 domain proxy endpoints and their fixture-backed/non-production boundary.
- Updated React console documentation to describe the V3 Context page, fixture metadata display, and non-production data boundary.
- Updated React console Decision Center documentation to describe optional fixture-backed business context, no-linkage handling, and the no-inference boundary.
- Updated React console Analytics documentation to describe optional fixture-backed V3 domain analytics context, no-linkage handling, and the no-inference boundary.
- Updated React console Copilot documentation to describe optional fixture-backed V3 domain context retrieval while preserving ungrounded-answer warnings when knowledge-service returns no citations.
- Updated V3 architecture, implementation plan, and feature matrix documentation to make Phase 3A a planning-only predictive intelligence strategy gate before any model, API, database, or runtime prediction work.
- Updated V3 architecture, implementation plan, and feature matrix documentation to make Phase 3B a planning-only historical data contract before any feature-store, model, API, database, or runtime prediction implementation.
- Updated V3 architecture, implementation plan, and feature matrix documentation to make Phase 3C a synthetic fixture/data slice with no model, API, database, feature-store, or runtime prediction behavior changes.
- Updated V3 architecture, implementation plan, and feature matrix documentation to make Phase 3D an isolated fixture-validation slice and added it to `scripts/test-fast.sh`.
- Updated V3 architecture, implementation plan, and feature matrix documentation to make Phase 3E an offline baseline-artifact slice with no runtime prediction behavior changes, and added its tests to `scripts/test-fast.sh`.
- Updated Phase 3E baseline artifacts to include explicit `artifactSchemaVersion` and `artifactVersion` metadata for local validation/promotion.
- Updated V3 architecture, implementation plan, and feature matrix documentation to make Phase 3F a local metadata-only promotion slice with no runtime serving behavior changes, and added its tests to `scripts/test-fast.sh`.
- Updated RUL-service documentation to describe the V3 health-only prediction scaffold, disabled-by-default `V3_PREDICTION_ENABLE`, and the no-inference boundary.
- Updated V3 architecture, implementation plan, and feature matrix documentation to make Phase 3G a disabled-by-default health/status scaffold with no prediction inference or runtime decision behavior changes.
- Updated V3 architecture, implementation plan, and feature matrix documentation to make Phase 3H a reusable deterministic feature-engineering slice with no APIs, no inference, and no runtime decision behavior changes.
- Updated V3 architecture, implementation plan, and feature matrix documentation to make Phase 3I a disabled-by-default synthetic baseline inference API with no `/predict`, risk, agent, telemetry, decision, database, or Docker behavior changes.
- Updated V3 architecture, implementation plan, feature matrix, and RUL-service documentation to make Phase 3J deterministic rule-based prediction explainability only, with no SHAP, production attribution, `/predict`, risk, agent, telemetry, decision, database, or Docker behavior changes.
- Updated console-bff, React console, V3 architecture, implementation plan, and feature matrix documentation to make Phase 3K a read-only prediction BFF/UI demo slice with no risk, agent, telemetry, decision, database, or Docker behavior changes.
- Updated V3 architecture, implementation plan, and feature matrix documentation to make Phase 3L an offline no-Docker replay-validation slice, and added its tests to `scripts/test-fast.sh`.
- Updated V3 architecture, implementation plan, and feature matrix documentation to make Phase 3M a local governance-reporting slice, and added its tests to `scripts/test-fast.sh`.
- Updated V3 architecture, implementation plan, and feature matrix documentation to mark Phase 3 closed and Phase 4A as planning-only decision-intelligence work with no runtime behavior changes.
- Updated V3 architecture, implementation plan, feature matrix, and agent-service documentation to describe Phase 4B as an internal advisory foundation with no live decision behavior changes.
- Updated React console, V3 architecture, implementation plan, and feature matrix documentation to describe Phase 5D as read-only Digital Twin visualization with no backend, runtime decision, persistence, Docker, Neo4j, or production-data behavior changes.
- Updated V3 architecture, implementation plan, and feature matrix documentation to mark Phase 5 closed as a fixture-backed/read-only Digital Twin foundation with production Digital Twin work still deferred.
- Updated console-bff and V3 architecture, implementation plan, and feature matrix documentation to describe Phase 6A as internal context orchestration only, with no Copilot answer-generation, knowledge-service, LLM, Docker, database, or grounding-boundary changes.
- Updated Copilot documentation to clarify that Phase 6B surfaces operational context beside answers, but does not forward that context to knowledge-service and does not make uncited answers grounded.
- Updated V3 implementation, architecture, and feature matrix documentation to mark Phase 6D as closeout/validation only and move future Copilot context-forwarding work outside Phase 6.

## v2-development - Unreleased

### Added

- Read-only `GET /agent/decisions` endpoint in `agent-service` for paginated decision ledger browsing with basic filters.
- BFF pass-through endpoint `GET /api/bff/agent/decisions`.
- Operator console decision-center table backed by the existing agent decision ledger.
- Non-Docker unit/pass-through tests for the first fleet-wide decision center slice.
- Minimal incident replay runtime slice with `temp-excursion-basic` scenario, MQTT replay runner, dry-run mode, and non-Docker parser/validation tests.
- First telemetry simulator slice with deterministic normal, excursion, door-open, telemetry-loss, duplicate, and out-of-order scenarios.
- Simulator-generated normal-journey fixture and replay runner support for dry-run replay of simulator JSON arrays.
- Deterministic explanation objects for RUL predictions and risk transitions, covering rule summaries, thresholds, measurements, confidence source, fallback source, and rule IDs.
- Expandable Decision Center explanation detail using existing ledger reason, action, and guardrail fields.
- First RUL training pipeline scaffold with data contract, synthetic CSV fixture, local per-commodity baseline trainer, metrics output, and artifact-output tests.
- Optional MLflow logging scaffold for RUL training outputs, including training parameters, data contract version, per-commodity metrics, and local model artifacts.
- Disabled-by-default RUL local artifact loader for baseline training JSON artifacts, with graceful fallback to deterministic runtime behavior.
- Local RUL model promotion metadata utility with artifact validation, champion/challenger registry updates, rollback support, and promotion-history tests.
- Read-only RUL `/model/health` endpoint reporting disabled/enabled model-loading state, sanitized artifact-path presence, loaded/failed commodities, fallback status, artifact/model versions, and optional registry metadata summary.
- Read-only analytics foundation with `GET /api/bff/analytics/summary` and a console Analytics page for existing agent decision KPIs and best-effort RUL model health.
- Read-only operator Copilot foundation with BFF `POST /api/bff/copilot/ask` proxying the existing knowledge-service copilot endpoint and a console Copilot page for upstream answers, citations, insufficient-context responses, and service errors.
- Read-only ontology/business-rule metadata foundation for facilities, warehouses, transport lanes, customers, customer priority, and SLA policies with config-backed lookup APIs.
- Read-only analytics ontology enrichment section for customer priority, SLA policy, transport lane, facility, and warehouse dimensions when decision records already contain explicit ontology linkage fields.
- Read-only Copilot context enrichment status for optional container, customer, lane, facility, warehouse, and SLA policy IDs, backed by best-effort ontology/business-rule lookups.
- No-Docker fast validation script `scripts/test-fast.sh` for Maven tests, RUL pytest, replay tests, simulator tests, and console TypeScript/Vite build.
- No-Docker replay regression fixtures for normal journey, temperature excursion, and telemetry loss under `deploy/replay/regression/`.
- Replay regression tests covering deterministic simulator output, replay runner acceptance, dry-run MQTT payload counts, duplicate sequence-number representation, and out-of-order timestamp representation.
- Frontend Vitest + React Testing Library foundation for the console Analytics, Copilot, and Agent Decision Center pages.
- Console-facing BFF contract fixtures and no-Docker tests for agent decisions, analytics summary, and copilot ask response shapes.
- Dev-only console mock auth mode enabled by `VITE_AUTH_MODE=mock` for no-Docker browser testing without Keycloak.
- Dev-only console mock API mode enabled by `VITE_API_MODE=mock` for no-Docker browser testing without BFF services.
- Mock API local interaction behavior for alert acknowledge/snooze, pending approval approve/reject, and kill-switch toggle UI flows.
- Dev-only live mock simulation mode enabled by `VITE_MOCK_LIVE=true` when `VITE_API_MODE=mock` is active.
- Local dynamic mock audit at `docs/V2_LOCAL_DYNAMIC_MOCK_AUDIT.md`.
- Frontend-only live mock closed loop for approval-triggered corrective action, recovery, alert resolution, and analytics updates.
- No-Docker V2 local smoke script `scripts/smoke-v2-local.sh` covering the fast lane plus replay and simulator dry-runs.
- V2 smoke test report template at `docs/V2_SMOKE_TEST_REPORT.md`.
- No-Docker local benchmark script `scripts/benchmark-v2-local.sh` for approximate developer workflow timings.
- Generated local benchmark report at `docs/V2_PERFORMANCE_REPORT.md`.
- V2 release checklist at `docs/V2_RELEASE_CHECKLIST.md`.
- Docker/Testcontainers verification plan at `docs/V2_DOCKER_VERIFICATION_PLAN.md`.
- V2 presentation/demo storyline at `docs/V2_PRESENTATION_STORYLINE.md`, including honest wording
  for mock modes, analytics limitations, Copilot grounding, and production-readiness boundaries.

### Changed

- Changed the Docker Compose MLflow host/browser port default to `5001:5000` to avoid macOS host port `5000` conflicts while preserving the internal Docker URL `http://mlflow:5000`.
- Updated V2 planning and service documentation to mark read-only decision browsing as implemented and keep audit-lineage/detail work scoped as follow-up.
- Updated incident replay documentation to distinguish the implemented local runner from deferred replay lineage, UI, and Docker smoke proof.
- Linked incident replay documentation to the simulator for generated telemetry datasets.
- Documented the simulator-to-replay workflow and the current carrier metadata limitation for raw simulator JSON.
- Documented deterministic explanations as rule explanations, not SHAP/model attribution, with no prediction or risk behavior changes.
- Documented that the RUL training scaffold is offline only and is not wired into runtime inference, MLflow, or ONNX promotion yet.
- Documented RUL model naming convention `cold-chain-rul-<commodity>` and clarified that MLflow logging is opt-in and not serving integration.
- Documented `RUL_ENABLE_MODEL_LOADING` and `RUL_MODEL_ARTIFACT_PATH` as experimental local loader settings, disabled by default.
- Documented that RUL model promotion updates local registry metadata only and does not deploy or change runtime selection.
- Documented the RUL model health endpoint and its no-internal-path disclosure boundary.
- Documented analytics limitations: no dedicated analytics service, no time-windowed trends yet, and decision breakdowns are based on currently fetched ledger data.
- Documented the Copilot integration boundary: BFF pass-through only, no local answer generation, and no new knowledge-service behavior.
- Documented ontology/business-rule lookup boundaries: metadata only, no risk/RUL/telemetry/agent runtime consumption yet.
- Documented analytics enrichment limitations: no invented ontology analytics and empty sections when decision-to-ontology linkage is not yet present.
- Documented that Copilot context metadata is not forwarded to knowledge-service yet because `/ask` currently supports only `query` and `topK`.
- Documented the fast test lane separately from Docker/Testcontainers verification.
- Documented replay regression fixtures as dry-run/no-Docker checks, not full MQTT or Docker smoke verification.
- Documented frontend component tests as no-Docker checks that mock BFF/API calls and do not require backend services.
- Documented console-bff contract tests as permissive shape checks that allow additive fields while verifying nullable/fallback behavior.
- Documented mock auth as an explicit local-development flag that is not the default and does not change backend auth.
- Documented mock API as an explicit local-development flag that is not the default and does not change backend behavior.
- Documented that mock API interactions update local browser state only and do not validate backend write behavior.
- Documented live mock simulation as local frontend-only state advancement, not real backend streaming.
- Documented that live mock simulation records blocked/halted mock decisions when the local mock kill switch is enabled.
- Documented live mock recovery as local frontend simulation, not real backend execution or persistence.
- Documented the V2 local smoke workflow as no-Docker validation that does not replace Docker/Testcontainers verification.
- Documented local benchmark results as no-Docker developer workflow evidence, not production or Docker/Testcontainers performance.
- Documented Docker/Testcontainers verification as `NOT YET RUN` until the Docker plan is executed and recorded.
- Updated the Copilot page to visibly label upstream answers without citations/sources as
  ungrounded and unverified instead of implying grounded RAG evidence.
- Updated `scripts/test-fast.sh` to prefer the known-good NVM Node binary when present, avoiding the
  local Homebrew Node/ICU failure during console tests and builds.

## v1.0-mvp - 2026-06-30

### Added

- Top-level V1 MVP release documentation.
- MVP audit, known limitations, release notes, and presentation validation documents.
- `VERSION` marker for `v1.0-mvp`.
- Ontology integration assertions for as-of graph lookup, carrier reassignment, config-seeded thermal profile lookup, and mixed-load tightest tolerance.
- Flat ontology resolver unit tests so Surefire executes the FR-ONT-01/02 and EC-BIZ-03 assertions.

### Changed

- Updated stale service READMEs for `agent-service`, `device-registry-service`, `feature-service`, and `web/console`.
- Corrected integration notes to state the repository has 14 backend application services in compose, not 16 microservices.
- Removed misleading stale "TODO implement" comments from implemented ontology service/controller paths.

### Verified

- Java unit/topology tests with `mvn test`.
- Ontology test compilation/unit path with `mvn -pl ontology-service -am test`.
- Python RUL tests with `./.venv/bin/python -m pytest -q`.
- React console production build using a working NVM Node binary.

### Known Issues

- Full Docker/Testcontainers `mvn verify` was not completed in this audit because Docker was unavailable.
- `npm run build` uses the Homebrew Node on this machine, which fails due to a missing ICU library; the same build passes with NVM Node.
- Real RUL model training/promotion remains V2/production-hardening work.
