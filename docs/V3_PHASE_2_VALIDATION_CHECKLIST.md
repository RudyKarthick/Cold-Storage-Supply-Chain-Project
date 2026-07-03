# V3 Phase 2 Validation Checklist

Status: practical validation checklist for closing V3 Phase 2.

Use this checklist before treating Phase 2 as complete or before starting Phase 3 implementation.

## Repository State

- [ ] Work is on `v3-development`.
- [ ] `git status --short` has been reviewed.
- [ ] Any modified files are intentional.
- [ ] Generated test artifacts are not included as source changes.
- [ ] No unrelated runtime changes were added during the completion pass.

## Phase Coverage

- [ ] Phase 2A domain model exists: `docs/V3_PHASE_2A_DOMAIN_MODEL.md`.
- [ ] Phase 2B fixtures exist under `docs/fixtures/v3/`.
- [ ] Phase 2B fixture documentation exists: `docs/V3_PHASE_2B_DOMAIN_FIXTURES.md`.
- [ ] Phase 2C graph query design exists: `docs/V3_PHASE_2C_GRAPH_QUERY_DESIGN.md`.
- [ ] Phase 2D fixture validation documentation exists: `docs/V3_PHASE_2D_FIXTURE_VALIDATION.md`.
- [ ] Phase 2E read-only loader documentation exists: `docs/V3_PHASE_2E_READ_ONLY_DOMAIN_LOADER.md`.
- [ ] Phase 2F ontology domain API documentation exists: `docs/V3_PHASE_2F_DOMAIN_QUERY_APIS.md`.
- [ ] Phase 2G BFF proxy documentation exists: `docs/V3_PHASE_2G_BFF_DOMAIN_CONTEXT_PROXY.md`.
- [ ] Phase 2H Domain Context UI documentation exists: `docs/V3_PHASE_2H_DOMAIN_CONTEXT_UI.md`.
- [ ] Phase 2I Decision Context enrichment documentation exists: `docs/V3_PHASE_2I_DECISION_CONTEXT_ENRICHMENT.md`.
- [ ] Phase 2J Analytics domain enrichment documentation exists: `docs/V3_PHASE_2J_ANALYTICS_DOMAIN_ENRICHMENT.md`.
- [ ] Phase 2K Copilot domain context documentation exists: `docs/V3_PHASE_2K_COPILOT_DOMAIN_CONTEXT.md`.

## Architecture Boundaries

- [ ] V3 domain context is labeled fixture-backed reference data only.
- [ ] V3 domain responses preserve `fixtureBacked=true`.
- [ ] V3 domain responses preserve `productionData=false`.
- [ ] V3 domain responses preserve `source=docs/fixtures/v3`.
- [ ] UI surfaces display fixture warnings prominently.
- [ ] No production customer, carrier, facility, or Miami-Dade integration claim is introduced.
- [ ] No Neo4j, Neptune, or graph database dependency is introduced.
- [ ] No new graph persistence is introduced.
- [ ] No mutation endpoints are added for V3 domain context.
- [ ] No decision, risk, RUL, telemetry, agent, guardrail, notification, or audit behavior is changed.
- [ ] Decision Center, Analytics, and Copilot do not infer relationships from unsupported fields.
- [ ] Copilot answers without citations remain labeled `Ungrounded`.

## Documentation Consistency

- [ ] `docs/V3_IMPLEMENTATION_PLAN.md` lists Phases 2A through 2K.
- [ ] `docs/V3_IMPLEMENTATION_PLAN.md` keeps persistent/verified linkage as future work.
- [ ] `docs/V3_ARCHITECTURE.md` describes the Phase 2F through 2K boundaries.
- [ ] `docs/V3_FEATURE_MATRIX.md` distinguishes V2, V3 target, and future capabilities.
- [ ] `CHANGELOG.md` lists Phase 2A through 2K additions.
- [ ] `web/console/README.md` describes V3 Context, Decision Center, Analytics, and Copilot fixture-backed context accurately.
- [ ] `console-bff/README.md` documents V3 domain proxy metadata preservation and unavailable/404 behavior.
- [ ] No doc claims production graph data, production RAG, or production ML quality from Phase 2.

## Test Validation

Run:

```bash
./scripts/test-fast.sh
```

Expected:

- [ ] Maven/Spring tests pass.
- [ ] RUL pytest passes.
- [ ] Replay unit/regression tests pass.
- [ ] Simulator tests pass.
- [ ] Console component tests pass.
- [ ] Console TypeScript build passes.
- [ ] Console Vite build passes.

Known acceptable warning:

- [ ] Vite may warn about large bundle chunks. This is not a Phase 2 functional failure.

## No-Docker Boundary

- [ ] This validation does not claim Docker/Testcontainers verification.
- [ ] Full-stack Docker verification remains separate.
- [ ] No MQTT broker, Kafka broker, Keycloak, or backend service process is required for this checklist.

## Ready For Phase 3 Gate

Phase 3 may begin only when:

- [ ] Phase 2 report exists: `docs/V3_PHASE_2_COMPLETION_REPORT.md`.
- [ ] This checklist has been reviewed.
- [ ] `./scripts/test-fast.sh` passes.
- [ ] Fixture-backed versus production-data boundaries remain explicit.
- [ ] Phase 3 scope is planned before adding new product features.

Phase 3 must preserve:

- [ ] Deterministic RUL fallback unless explicitly changed behind a safe flag.
- [ ] Existing risk thresholds and risk transition behavior.
- [ ] Agent guardrails and human approval boundaries.
- [ ] Event schema compatibility.
- [ ] Replay/simulator determinism.
- [ ] Copilot citation and ungrounded-answer semantics.
