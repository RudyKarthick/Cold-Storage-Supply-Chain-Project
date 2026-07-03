# V3 Architecture

Status: target architecture document only. No V3 services or runtime behavior are implemented by this file.

## Architecture Direction

V3 should preserve the V2 event-driven microservice model and evolve it into an operational intelligence architecture. The goal is not to replace V2 services, but to connect them through richer business context, predictive signals, decision governance, replay evidence, and enterprise-ready interfaces.

## V2 Foundations That Remain

These V2 components should remain stable foundations unless a future implementation plan identifies a specific reason to change them:

- API Gateway: external routing and authentication boundary.
- Console BFF: operator-facing aggregation and command pass-through.
- Telemetry ingestion: validation, canonicalization, deduplication, archive, and quarantine.
- MQTT-to-Kafka bridge: device-style ingress path.
- Risk service: deterministic risk transitions, hysteresis, telemetry-lost behavior, and explanations.
- Notification service: alert lifecycle, acknowledge, snooze, and delivery records.
- Audit service: hash-chained audit records and lineage.
- Authentication: Keycloak/OIDC as the normal auth path.
- Replay and simulator foundations: deterministic scenario generation and dry-run replay.
- Shared event library: canonical event contracts across services.

## Services Expected To Evolve

- Ontology service: evolve from metadata lookup into a richer business ontology and knowledge graph boundary.
- Knowledge service: evolve from document retrieval into governed enterprise RAG and operational context retrieval.
- RUL service: evolve from scaffolded training/model loading into evaluated predictive intelligence.
- Agent service: evolve from rule/guardrail decisioning into business-context-aware decision intelligence while preserving HITL.
- Console BFF: evolve read models for operational intelligence, knowledge graph, and scenario comparison.
- React console: evolve from dashboard pages into investigation, simulation, and decision intelligence workflows.
- Analytics capability: evolve from summary KPIs into operational intelligence metrics and trend views.

## Possible Future Services

These are candidates, not immediate implementation commitments:

- Knowledge Graph Service: graph-oriented query boundary for shipments, containers, customers, lanes, facilities, policies, alerts, decisions, and replay runs.
- Prediction Intelligence Service: model monitoring, forecast aggregation, confidence reporting, and drift signals.
- Digital Twin Service: scenario state, simulated lane/facility/container behavior, and what-if comparison.
- Enterprise Integration Adapters: SAP/TMS/WMS/ERP/weather/traffic/IoT connectors behind anti-corruption layers.
- Observability Control Plane: service health, business KPIs, trace views, and release evidence.

## Phase 2A Knowledge Graph Design

The Phase 2A domain design is documented in `docs/V3_PHASE_2A_DOMAIN_MODEL.md`. It defines the initial business graph around Customer, Shipment, Container, Device, Commodity, SLA Policy, Transport Lane, Facility, Warehouse, Carrier, Operator, Alert, Risk State, Decision, Recommendation, Approval, Audit Event, Replay Run, and Incident.

The graph should begin as a read-only context layer. Its first responsibility is to answer operational questions such as why a shipment is critical, which customer and SLA are affected, what decision was made, whether approval occurred, and whether the incident can be replayed.

Phase 2A does not require a new service. Future implementation may either evolve ontology-service into a richer read-only graph boundary or add a dedicated Knowledge Graph Service if query complexity, persistence requirements, or ownership boundaries justify it.

## Phase 2B Fixture Boundary

The Phase 2B fixtures are stored in `docs/fixtures/v3/` and documented in `docs/V3_PHASE_2B_DOMAIN_FIXTURES.md`. They are fictional Miami-Dade reference data for future graph/query design only.

The fixtures are intentionally outside `ontology-service/src/main/resources` for now. This prevents accidental runtime loading or implied service behavior before Phase 2C defines validation, ownership, and read-only API boundaries.

## Phase 2C Graph Query Boundary

The Phase 2C query design is documented in `docs/V3_PHASE_2C_GRAPH_QUERY_DESIGN.md`. The recommended path is to extend ontology-service first with a disabled-by-default or fixture/test-profile in-memory YAML loader after validation tests are designed.

No production graph database should be introduced yet. Neo4j or another graph database becomes justified only if real query depth, data volume, effective-dating, or cross-service traversal requirements exceed what a typed read-only ontology/context layer can safely provide.

The initial graph query boundary should support shipment context, customer impact, decision context, incident timeline, lane risk view, and replay-linked incident context. Responses must expose `missingContext`, fixture source metadata, and fictional-data boundaries.

## Phase 2D Fixture Validation Boundary

The Phase 2D fixture validation foundation is documented in `docs/V3_PHASE_2D_FIXTURE_VALIDATION.md`. It adds isolated ontology-service Java validation classes that are invoked only by tests.

This validation layer checks fictional V3 fixture integrity before any future read-only graph loading. It does not expose REST APIs, does not load fixtures at application startup, does not persist graph data, and does not influence RUL, risk, telemetry, agent, alert, guardrail, or audit behavior.

## Phase 2E Read-Only Loader Boundary

The Phase 2E internal loader foundation is documented in `docs/V3_PHASE_2E_READ_ONLY_DOMAIN_LOADER.md`. It adds an isolated in-memory graph representation that assembles validated V3 fixtures into safe lookup and context objects.

The loader is not wired into Spring startup, does not expose endpoints, and is exercised only by tests. It prepares the implementation surface for a later Phase 2F read-only query API without changing existing runtime behavior.

## Phase 2F Domain Query API Boundary

The Phase 2F domain query API is documented in `docs/V3_PHASE_2F_DOMAIN_QUERY_APIS.md`. It exposes read-only ontology-service endpoints under `/v3/domain/...` for shipment context, customer impact, incident timeline, and replay-linked incident context.

These APIs are fixture-backed reference APIs. Responses must include `fixtureBacked=true`, `source=docs/fixtures/v3`, `productionData=false`, and a warning that the data is reference-only. The APIs do not mutate state, do not expose graph persistence, and do not change existing V2 ontology/business-rule endpoints.

## Phase 2G BFF Proxy Boundary

The Phase 2G BFF proxy is documented in `docs/V3_PHASE_2G_BFF_DOMAIN_CONTEXT_PROXY.md`. It exposes console-facing read-only proxy routes under `/api/bff/v3/domain/...` and forwards ontology-service V3 domain responses without removing fixture metadata or warnings.

The BFF proxy does not generate domain context, does not infer missing relationships, does not modify frontend behavior, and does not change decision, risk, RUL, telemetry, agent, or ontology behavior.

## Phase 2H Domain Context UI Boundary

The Phase 2H console UI is documented in `docs/V3_PHASE_2H_DOMAIN_CONTEXT_UI.md`. It adds a read-only `V3 Context` page to the React console for shipment context, customer impact, incident timeline, and replay-linked incident context lookups.

The page consumes the Phase 2G BFF proxy endpoints and displays `fixtureBacked`, `source`, `productionData`, and warning metadata prominently. It does not mutate data, does not hide the fixture-backed reference-data boundary, and does not change decision, risk, RUL, telemetry, agent, guardrail, or ontology behavior.

## Phase 2I Decision Context Enrichment Boundary

The Phase 2I Decision Center enrichment is documented in `docs/V3_PHASE_2I_DECISION_CONTEXT_ENRICHMENT.md`. It adds a read-only `Business Context` panel inside expanded decision details when the decision record already contains explicit V3 domain linkage fields such as `shipmentId`, `customerId`, `incidentId`, or `replayRunId`.

The console does not infer missing linkage from unrelated fields and does not create domain relationships. If no supported linkage exists, it shows that no domain linkage is available yet. Any loaded context preserves `fixtureBacked`, `source`, `productionData`, and warning metadata from the V3 domain APIs.

## Phase 2J Analytics Domain Enrichment Boundary

The Phase 2J Analytics enrichment is documented in `docs/V3_PHASE_2J_ANALYTICS_DOMAIN_ENRICHMENT.md`. It adds read-only fixture-backed domain summary cards to the Analytics page when the analytics summary already includes explicit V3 domain linkage IDs.

The analytics backend aggregation behavior is unchanged. The console does not infer domain context from aggregate counts, labels, or decision outcomes. If no supported linkage exists, it shows that no V3 domain linkage is available for analytics yet. Any loaded context preserves `fixtureBacked`, `source`, `productionData`, and warning metadata.

## Phase 2K Copilot Domain Context Boundary

The Phase 2K Copilot enrichment is documented in `docs/V3_PHASE_2K_COPILOT_DOMAIN_CONTEXT.md`. It adds optional read-only V3 domain ID fields to the Copilot page and displays retrieved shipment, customer, incident, or replay context alongside the answer.

This does not change `knowledge-service` behavior or introduce production RAG claims. Retrieved domain context is not treated as an answer citation. If the Copilot answer has no returned sources, it remains labeled `Ungrounded` even when fixture-backed domain context is displayed.

## Phase 3A Predictive Intelligence Boundary

The Phase 3A Predictive Intelligence strategy is documented in `docs/V3_PHASE_3A_PREDICTIVE_INTELLIGENCE.md`. It defines future prediction use cases, input contracts, output shape, explainability expectations, degraded-mode behavior, success metrics, and risks.

Phase 3A is planning-only. It does not implement prediction models, introduce ML libraries, add databases, expose new APIs, or change runtime prediction behavior. Deterministic V2 behavior, RUL fallback, risk evaluation, agent guardrails, telemetry schemas, and human approval boundaries remain unchanged.

Future predictive services or APIs must treat predictions as advisory signals with visible confidence, horizon, explanation summary, and degraded-mode behavior. Prediction unavailability must not block deterministic risk, alerting, or decision workflows.

## Phase 3B Historical Prediction Data Boundary

The Phase 3B historical prediction data contract is documented in `docs/V3_PHASE_3B_HISTORICAL_PREDICTION_DATA_CONTRACT.md`. It defines future dataset fields for telemetry features, risk transitions, alerts, decisions, approvals, incidents, replay runs, domain context, and labels.

Phase 3B is planning-only. It does not add a feature store, database, API, model, ML dependency, or runtime prediction path. Its main architectural role is to prevent future prediction work from using undocumented data assumptions, leaking future outcomes into features, or mixing fixture/synthetic data with production observations without explicit metadata.

## Phase 3C Synthetic Prediction Fixture Boundary

The Phase 3C synthetic prediction fixtures are documented in `docs/V3_PHASE_3C_SYNTHETIC_PREDICTION_FIXTURES.md` and stored under `docs/fixtures/v3/prediction/`. They provide fictional rows for telemetry feature windows, risk transitions, alerts, decisions, approvals, incidents, replay runs, domain context linkage, and prediction labels.

Phase 3C does not add runtime loading, APIs, databases, feature stores, models, or ML dependencies. The fixture files are reference data only and must remain separated from production observations through `dataOrigin=SIMULATED`, `fixtureBacked=true`, and `productionData=false`.

## Phase 3D Prediction Fixture Validation Boundary

The Phase 3D prediction fixture validation slice is documented in `docs/V3_PHASE_3D_PREDICTION_FIXTURE_VALIDATION.md`. It adds isolated Python tooling under `scripts/` to validate the Phase 3C CSV fixtures and test that broken temporary fixture copies fail validation.

This validation remains outside runtime services. It does not load fixtures into application startup, expose endpoints, create storage, implement models, or change prediction behavior. Its purpose is to guard the synthetic fixture contract before future dataset-builder or prediction-engine work begins.

## Phase 3E Baseline Prediction Trainer Boundary

The Phase 3E offline baseline trainer is documented in `docs/V3_PHASE_3E_BASELINE_PREDICTION_TRAINER.md`. It adds a local stdlib-only script under `scripts/` that validates the Phase 3C CSV fixtures, computes observed-label-rate baselines for selected prediction targets, and writes `metrics.json`, `baseline_model.json`, and `feature_summary.json` to a user-specified output directory.

The artifacts are explicitly marked `fixtureBacked=true`, `productionData=false`, `modelType=baseline`, and `trainingData=synthetic`. They are not loaded by services, exposed through APIs, registered in a model registry, or used by runtime decisions. Deterministic V2 behavior remains the active operational path.

## Phase 3F Prediction Artifact Promotion Boundary

The Phase 3F artifact validation and promotion metadata slice is documented in `docs/V3_PHASE_3F_PREDICTION_ARTIFACT_PROMOTION.md`. It adds local scripts that validate Phase 3E artifacts and maintain a JSON registry with champion, challengers, promotion history, operator, timestamp, artifact reference, and rollback metadata.

This registry is metadata only. It is not a runtime model registry, deployment controller, API, database, or serving configuration. All promoted artifacts remain marked as synthetic, fixture-backed, non-production, and `runtimeServing=false`.

## Phase 3G Runtime Prediction Scaffold Boundary

The Phase 3G runtime prediction scaffold is documented in `docs/V3_PHASE_3G_RUNTIME_PREDICTION_SCAFFOLD.md`. It adds a disabled-by-default RUL-service health/status path:

```http
GET /v3/predictions/health
```

The scaffold uses `V3_PREDICTION_ENABLE=false` by default. When explicitly enabled with `V3_PREDICTION_ARTIFACT_PATH`, it reads validated Phase 3E/3F baseline artifact metadata in read-only mode and reports loaded targets, synthetic/non-production metadata, and fallback/inactive reasons.

Phase 3G does not expose prediction inference, alter `/predict`, change risk evaluation, change agent decisions, add storage, or modify Docker. `inferenceAvailable=false` remains explicit in the health response.

## Phase 3H Feature Engineering Boundary

The Phase 3H feature engineering pipeline is documented in `docs/V3_PHASE_3H_FEATURE_ENGINEERING.md`. It adds deterministic calculators inside `rul-service` for temperature, humidity, battery, telemetry, alert, shipment, and decision features.

The module is reusable but not wired into serving. It does not expose APIs, change `/predict`, modify runtime RUL behavior, change risk evaluation, affect agent decisions, add persistence, or modify Docker. Feature vector construction includes leakage validation so outcome-like fields cannot be added as model inputs.

## Phase 3I Prediction Inference API Boundary

The Phase 3I prediction inference API is documented in `docs/V3_PHASE_3I_PREDICTION_INFERENCE_API.md`. It adds:

```http
POST /v3/predictions/infer
```

The endpoint is disabled by default through `V3_PREDICTION_ENABLE=false`. When explicitly enabled and pointed at valid Phase 3E/3F baseline artifacts, it returns synthetic reference prediction scores from baseline artifact rates.

This API is separate from `/predict`. It does not change deterministic RUL behavior, risk evaluation, telemetry processing, agent decisions, guardrails, storage, Docker, or service-to-service event flow. Predictions are not wired into decision recommendations yet.

## Phase 3J Prediction Explainability Boundary

The Phase 3J prediction explainability slice is documented in `docs/V3_PHASE_3J_PREDICTION_EXPLAINABILITY.md`. It extends only the V3 inference response shape with deterministic explanation metadata for each target:

- summary,
- top signals from the submitted feature vector,
- confidence reason,
- business interpretation,
- limitations,
- recommended operator review,
- evidence fields used.

This is rule-based explanation of a synthetic baseline response. It is not SHAP, not learned model attribution, and not production ML explainability. It does not change `/predict`, deterministic RUL behavior, risk evaluation, telemetry processing, agent decisions, guardrails, storage, Docker, or service-to-service event flow.

## Phase 3K Prediction BFF and Console UI Boundary

The Phase 3K prediction BFF/UI slice is documented in `docs/V3_PHASE_3K_PREDICTION_BFF_UI.md`. It adds:

```http
POST /api/bff/v3/predictions/infer
```

as a console-facing proxy to RUL-service `POST /v3/predictions/infer`, plus a read-only React `V3 Predictions` page.

The BFF preserves upstream synthetic/reference metadata and explanation fields instead of computing predictions. The console displays scores, confidence, explanations, top signals, limitations, and fixture/non-production warnings. Mock API mode provides representative local data for no-Docker UI testing.

This phase does not change `/predict`, deterministic RUL behavior, risk evaluation, telemetry processing, agent decisions, guardrails, persistence, Docker, or event flow. Predictions remain visible-only and are not wired into recommendations or automation.

## Phase 3L Prediction Replay Validation Boundary

The Phase 3L prediction replay validation slice is documented in `docs/V3_PHASE_3L_PREDICTION_REPLAY_VALIDATION.md`. It adds an offline no-Docker evaluator:

```bash
python3 scripts/evaluate_v3_prediction_baseline.py
```

The evaluator validates the synthetic prediction fixtures, validates local baseline artifacts, computes baseline predictions for synthetic labels, and writes `evaluation_report.json`, `prediction_results.csv`, and `confusion_summary.json` to a caller-provided output directory.

All evaluation outputs remain marked `fixtureBacked=true`, `productionData=false`, `trainingData=synthetic`, and `evaluationType=offline_replay_validation`. This is local evidence generation only. It does not call RUL-service, expose APIs, enable runtime predictions, change `/predict`, change risk evaluation, change telemetry processing, affect agent decisions, add storage, modify Docker, or alter event flow.

## Phase 3M Prediction Governance Report Boundary

The Phase 3M prediction analytics and governance report slice is documented in `docs/V3_PHASE_3M_PREDICTION_GOVERNANCE_REPORT.md`. It adds an offline report generator:

```bash
python3 scripts/generate_v3_prediction_governance_report.py
```

The generator reads validated baseline artifacts, optional local promotion registry metadata, and Phase 3L evaluation outputs. It writes a Markdown report and can optionally write a JSON summary.

The report summarizes artifact metadata, training data provenance, synthetic/non-production boundaries, prediction targets, evaluation metrics, confusion summaries, target coverage, promotion status, known limitations, and recommended next actions. It explicitly states that the evidence is not production-ready.

This phase is local governance reporting only. It does not call runtime prediction endpoints, expose APIs, enable predictions, modify `/predict`, affect risk evaluation, change telemetry processing, affect agent decisions, add persistence, modify Docker, or alter event flow.

## Phase 3 Closeout Boundary

Phase 3 is closed by `docs/V3_PHASE_3_COMPLETION_REPORT.md` and `docs/V3_PHASE_3_VALIDATION_CHECKLIST.md`. The closeout confirms that predictive intelligence remains synthetic/reference-only, disabled by default, and not integrated into risk, agent, telemetry, or production decision behavior.

The closeout does not introduce runtime behavior. It is a documentation and validation checkpoint before Phase 4 planning.

## Phase 4A Decision Intelligence Planning Boundary

The Phase 4A decision intelligence plan is documented in `docs/V3_PHASE_4A_DECISION_INTELLIGENCE_PLAN.md`. It defines how future phases should connect:

- prediction outputs,
- domain context,
- risk state,
- recommendation logic,
- human approval,
- audit lineage,
- guardrails.

Phase 4A is planning-only. It does not implement recommendation logic, change agent decision generation, change risk evaluation, change RUL prediction, change telemetry schemas, add storage, modify Docker, or expose new runtime behavior.

Future Phase 4 implementation must keep predictions advisory, preserve human approval for sensitive actions, include guardrail outcomes in recommendation details, audit all recommendation decisions, and represent missing domain context honestly instead of inventing linkage.

## Phase 4B Decision Intelligence Foundation Boundary

The Phase 4 Batch 1 decision intelligence foundation is documented in `docs/V3_PHASE_4B_DECISION_INTELLIGENCE_FOUNDATION.md`. It adds internal agent-service domain models and deterministic scoring for advisory recommendation ranking:

- decision context,
- prediction summary,
- domain context summary,
- risk state summary,
- recommendation option,
- recommendation ranking,
- deterministic scorer,
- explanation builder.

The scorer is rule-based, local, and does not call LLMs or external systems. It can rank options for future preview workflows, but it does not execute actions, mutate decision ledger rows, change `AgentDecisionService`, or influence live decisions.

This phase preserves HITL, guardrails, kill switch, audit, RUL, risk, telemetry, database, Docker, and event-flow boundaries.

## Phase 4C Business Policies and Governance Boundary

Phase 4C is documented in `docs/V3_PHASE_4C_BUSINESS_POLICIES_GOVERNANCE.md`. It extends the internal agent-service decision intelligence package with deterministic business policy evaluation and qualitative cost/impact estimation:

- customer priority policy,
- SLA urgency policy,
- commodity sensitivity policy,
- pharma/HITL policy,
- weather/disruption placeholder policy,
- guardrail blocking policy,
- low/medium/high operational cost and business impact categories.

Policy signals can influence advisory recommendation ranking inside the isolated scorer, but they do not alter live `AgentDecisionService` behavior, execute actions, mutate decisions, change guardrail logic, call LLMs, add persistence, or modify event schemas.

Guardrail-blocked options remain non-executable. HITL-required options are explicitly marked for human review. Weather/disruption remains a placeholder signal until future verified operational data sources are connected.

## Phase 4D Advisory Recommendation API Boundary

Phase 4D is documented in `docs/V3_PHASE_4D_ADVISORY_RECOMMENDATION_API_UI.md`. It exposes the internal advisory scorer through:

- `POST /v3/decision-intelligence/recommendations` in agent-service,
- `POST /api/bff/v3/decision-intelligence/recommendations` in console-bff,
- a React console `V3 Recommendations` page.

The endpoint returns ranked advisory options, score, rank, confidence, policy factors, guardrail status, HITL requirement, cost/impact estimate, explanations, limitations, `advisoryOnly=true`, and `executable=false`.

This remains outside the live decision execution path. It does not change `AgentDecisionService`, mutate decision ledger rows, publish actions, execute actions, alter risk/RUL behavior, call LLMs, add persistence, or modify Docker/event schemas.

## Phase 4E Runtime Advisory Visibility Boundary

Phase 4E is documented in `docs/V3_PHASE_4E_RUNTIME_ADVISORY_INTEGRATION.md`. It makes advisory recommendations visible across existing operator surfaces while preserving the V2 runtime path:

- Decision Center can compare a current decision with an attached advisory recommendation when metadata exists.
- Analytics can show advisory-only recommendation frequency, categories, policy usage, HITL frequency, guardrail blocks, and confidence distribution.
- Replay dry-run mode can print historical decision versus current advisory recommendation comparison metadata.
- Agent-service advisory responses include `auditSeparationPreserved=true` and `auditRecordType=ADVISORY_RECOMMENDATION_METADATA_ONLY`.

This phase does not persist advisory audit records, overwrite executed decisions, mutate replay history, publish actions, execute recommendations, add databases, call LLMs, change Docker, or modify event schemas. Persistent advisory audit storage remains future work and must be separate from actual executed decision records.

## Phase 5A Digital Twin Planning Boundary

Phase 5A is documented in `docs/V3_PHASE_5A_DIGITAL_TWIN_PLAN.md`. It defines the target Digital Twin architecture for shipment, container, facility, lane, and incident timeline views.

The plan separates:

- current-state twin: latest known operational state,
- replay twin: historical or fixture-backed scenario reconstruction,
- future-state simulation: deterministic what-if planning.

The Digital Twin is planned as a read-first layer over domain context, prediction, decision intelligence, replay, and analytics. Phase 5A does not add a service, expose APIs, modify frontend behavior, add persistence, change Docker, alter event schemas, execute recommendations, or make production claims.

Future Digital Twin APIs must include metadata that distinguishes production data, fixture-backed data, replay-derived data, and simulated data. Missing relationships must be returned as unresolved references rather than inferred.

## Phase 5B Digital Twin Data Model Boundary

Phase 5B is documented in `docs/V3_PHASE_5B_DIGITAL_TWIN_DATA_MODEL.md`. It adds fictional Miami-Dade reference fixtures under `docs/fixtures/v3/digital-twin/` for:

- twin shipments,
- twin containers,
- twin facilities,
- twin lanes,
- twin route segments,
- twin timeline events,
- twin predicted states,
- twin advisory recommendations,
- twin replay snapshots.

The fixtures cover current-state, replay, and future-state examples, including normal route, delayed route, critical shipment recovery, and hurricane disruption scenarios. They are fixture-backed reference data only with `productionData=false`.

Phase 5B does not load fixtures into runtime services, expose APIs, add UI, introduce persistence, add services, modify Docker, change event schemas, alter decision/risk/RUL/agent behavior, or claim real customer, carrier, facility, or Miami-Dade integrations.

## Phase 5C Digital Twin Query Boundary

Phase 5C is documented in `docs/V3_PHASE_5C_DIGITAL_TWIN_VALIDATION_LOADER_API.md`. It validates the Digital Twin fixtures, loads classpath copies into an in-memory ontology-service graph, and exposes read-only ontology-service/BFF query APIs.

Ontology-service exposes:

- `GET /v3/digital-twin/shipments/{shipmentId}`
- `GET /v3/digital-twin/shipments/{shipmentId}/timeline`
- `GET /v3/digital-twin/lanes/{laneId}`
- `GET /v3/digital-twin/replay-snapshots/{replaySnapshotId}`

Console-bff exposes matching `/api/bff/v3/digital-twin/...` proxy endpoints. Responses preserve `fixtureBacked=true`, `source=docs/fixtures/v3/digital-twin`, `productionData=false`, and a reference-data warning.

Phase 5C does not add frontend UI, mutation endpoints, persistence, graph databases, Docker changes, LLM calls, production Digital Twin claims, or decision/risk/RUL/agent behavior changes.

## Phase 5D Digital Twin Console UI Boundary

Phase 5D is documented in `docs/V3_PHASE_5D_DIGITAL_TWIN_UI.md`. It adds a read-only React console page named `V3 Digital Twin` that consumes the existing console-bff V3 Digital Twin proxy APIs.

The UI can load shipment twin context, shipment timeline context, lane context, and replay snapshot context. It renders shipment, container, facility/lane, predicted-state, advisory overlay, timeline, and replay snapshot cards. The timeline visually distinguishes actual, predicted/simulated, advisory, and replay markers.

Every rendered result preserves and displays `fixtureBacked=true`, `source=docs/fixtures/v3/digital-twin`, `productionData=false`, and the fixture-backed reference-data warning. Mock API mode supplies representative Digital Twin data for no-Docker local testing with the same metadata boundary.

Phase 5D does not add mutation actions, change backend behavior, add persistence, introduce Neo4j, modify Docker, call LLMs, claim production Digital Twin capability, or change decision/risk/RUL/telemetry/agent behavior.

## Phase 5 Closeout Boundary

Phase 5 is closed by `docs/V3_PHASE_5_COMPLETION_REPORT.md` and `docs/V3_PHASE_5_VALIDATION_CHECKLIST.md`. The closeout confirms that the Digital Twin chain is complete only as a read-only, fixture-backed foundation:

- fictional fixture data,
- ontology-service validation and in-memory loading,
- read-only ontology-service APIs,
- read-only console-bff proxies,
- read-only React console visualization.

The closeout does not add new runtime behavior. It confirms no mutation endpoints, persistence, Neo4j, Docker changes, LLM calls, production data claims, or decision/risk/RUL/telemetry/agent behavior changes were introduced.

## Phase 6A Copilot Context Intelligence Boundary

Phase 6A is documented in `docs/V3_PHASE_6A_CONTEXT_INTELLIGENCE_ENGINE.md`. It adds an internal console-bff context orchestration layer that can assemble knowledge, prediction, decision, domain, Digital Twin, and replay context into an immutable bundle for future Copilot 2.0 workflows.

The engine uses rule-based intent classification only. It calculates context coverage, missing sections, fixture/non-production indicators, data freshness, and grounding readiness. It preserves fixture metadata from upstream V3 domain and Digital Twin responses.

Phase 6A does not change `POST /api/bff/copilot/ask`, does not change knowledge-service behavior, does not call LLMs, does not add prompt engineering, does not add databases, does not modify Docker, and does not remove grounded/ungrounded safeguards. Existing Copilot answers remain governed by the current knowledge-service citation/source boundary.

## Phase 6B Copilot Runtime Context Boundary

Phase 6B is documented in `docs/V3_PHASE_6B_COPILOT_RUNTIME_CONTEXT_INTEGRATION.md`. It wires the Phase 6A Context Intelligence Engine into the BFF Copilot response and React console display.

`POST /api/bff/copilot/ask` still forwards only `query` and `topK` to knowledge-service. The BFF adds operational context metadata to the response after assembling the context bundle. The response includes detected intent, context section summary, coverage score, missing context, grounding readiness, fixture metadata, and context warnings.

The React console shows this as an `Operational Context` panel. This panel is read-only and does not affect the answer, citations, sources, or insufficient-context behavior. An answer without knowledge-service citations remains labeled `Ungrounded`, even when operational context is available.

Phase 6B does not change knowledge-service behavior, does not call LLMs, does not add prompt orchestration, does not add persistence, does not modify Docker, does not mutate state, and does not change risk/RUL/agent/decision/replay/telemetry behavior.

## Phase 6C Operational Brief Boundary

Phase 6C is documented in `docs/V3_PHASE_6C_GROUNDED_OPERATIONAL_BRIEFS.md`. It adds a deterministic `OperationalBriefComposer` in console-bff and an `Operational Brief` panel in the React Copilot page.

The brief is generated from the already-assembled context bundle using fixed rules and templates. It includes situation, prediction/risk, advisory, Digital Twin, replay/incident, missing-context, operator-review, limitation, and evidence sections. Evidence references are identifiers already present in retrieved context, such as shipment, customer, incident, replay, lane, facility, prediction target, recommendation, policy, or twin snapshot IDs.

Phase 6C still forwards only `query` and `topK` to knowledge-service. The operational brief is not answer generation, not prompt engineering, not production RAG, and not source grounding. An answer without knowledge-service citations remains `Ungrounded` even when an operational brief is available.

Phase 6C does not mutate state, execute recommendations, change knowledge-service behavior, change decision/risk/RUL/agent/telemetry behavior, add persistence, modify Docker, or introduce LLM orchestration.

## Phase 6D Copilot 2.0 Closeout Boundary

Phase 6D is documented in `docs/V3_PHASE_6_COMPLETION_REPORT.md` and `docs/V3_PHASE_6_VALIDATION_CHECKLIST.md`. It formally closes Copilot 2.0 after the Context Intelligence Engine, runtime context integration, Operational Context panel, and deterministic Operational Brief work.

Phase 6D adds no product capability, endpoint, service, schema, LLM behavior, persistence, Docker change, or runtime decision behavior. Its purpose is validation and boundary confirmation only.

Future work such as structured context forwarding to knowledge-service, retrieval evaluation, source versioning, and refusal policy hardening must be planned as a later phase and must not weaken the existing citation-based grounded/ungrounded boundary.

## Target Event Flow

1. Telemetry enters through MQTT and is bridged to Kafka.
2. Ingestion validates, deduplicates, persists, and emits validated or quarantined telemetry.
3. Feature computation produces rolling cold-chain features.
4. RUL/predictive services produce forecasts and uncertainty.
5. Risk service transitions state and emits explainable risk changes.
6. Notification service manages alerts and operator lifecycle.
7. Agent/decision service proposes or suppresses governed actions with HITL and guardrails.
8. Audit service records terminal events and lineage.
9. Knowledge graph and analytics read models link events to business context.
10. Console and Copilot expose operational intelligence to humans.

## API Boundaries

- Public/browser traffic should continue through API Gateway and BFF.
- Backend services should retain service-owned APIs and event contracts.
- Knowledge graph and digital twin APIs should be read-first initially.
- Domain-context APIs should expose missing or unsupported linkages rather than infer customer, shipment, SLA, lane, facility, or carrier data.
- V3 graph query APIs should not affect RUL, risk, telemetry, agent, guardrail, alert, or audit behavior.
- Enterprise adapter APIs should be isolated behind anti-corruption layers.
- Copilot should receive structured context only through an explicit, tested contract.
- Event schema changes require compatibility review before implementation.

## Scalability Path

V3 should plan for:

- Horizontal Kafka consumers for ingestion, feature, prediction, risk, alerting, and analytics.
- Regional deployment boundaries for Miami-Dade and future regions.
- Kubernetes as a future runtime, not a V3 planning assumption.
- OpenTelemetry tracing and centralized logs/metrics.
- Separate read models for operator workflows and analytics.
- Replay-based validation for schema and behavior changes.

## Compatibility Constraints

- Deterministic fallback must remain available for prediction and decision paths.
- Human-in-the-loop and kill-switch controls must remain explicit.
- V3 must not require all future services to exist before improving a single workflow.
- Existing V2 APIs should remain backward-compatible unless a documented migration is approved.
- Mock/local demo behavior must remain clearly separate from production-like behavior.
