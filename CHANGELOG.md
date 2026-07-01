# Changelog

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
