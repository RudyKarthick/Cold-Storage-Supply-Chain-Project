# V3 Implementation Plan

Status: planning document only. This file does not authorize code changes.

## Phase 1: Vision & Architecture

Purpose: lock product direction before implementation.

Business value: prevents feature creep and aligns engineering work with enterprise operating needs.

Technical objective: define V3 service boundaries, roadmap, principles, and release gates.

Deliverables:

- V3 vision, product strategy, architecture, feature matrix, and principles.
- Architecture decision records for any new service proposal.
- V3 release criteria and documentation standards.

Dependencies: completed V2 docs and release evidence.

Risks: over-scoping V3 before validating product direction.

Completion criteria: stakeholders can explain V3 in one product narrative and identify phase order without ambiguity.

Suggested order: complete before all other phases.

Estimated complexity: Low.

## Phase 2: Knowledge Graph & Ontology

Purpose: create a connected business context layer.

Business value: links telemetry and decisions to customers, shipments, facilities, lanes, SLAs, policies, and incidents.

Technical objective: evolve ontology metadata into graph-ready relationships and query surfaces.

Deliverables:

- Phase 2A knowledge graph and business domain model in `docs/V3_PHASE_2A_DOMAIN_MODEL.md`.
- Phase 2B fictional read-only domain fixtures under `docs/fixtures/v3/`, documented in `docs/V3_PHASE_2B_DOMAIN_FIXTURES.md`.
- Phase 2C graph query design in `docs/V3_PHASE_2C_GRAPH_QUERY_DESIGN.md`, defining the safe path from fixtures to read-only query APIs without introducing a graph database yet.
- Phase 2D fixture validation foundation in `docs/V3_PHASE_2D_FIXTURE_VALIDATION.md` and isolated ontology-service validator tests.
- Phase 2E read-only in-memory domain loader foundation in `docs/V3_PHASE_2E_READ_ONLY_DOMAIN_LOADER.md` and isolated ontology-service graph/context tests.
- Phase 2F fixture-backed read-only ontology-service domain query APIs in `docs/V3_PHASE_2F_DOMAIN_QUERY_APIS.md`.
- Phase 2G read-only console-bff proxy endpoints in `docs/V3_PHASE_2G_BFF_DOMAIN_CONTEXT_PROXY.md`.
- Phase 2H read-only React console V3 Domain Context page in `docs/V3_PHASE_2H_DOMAIN_CONTEXT_UI.md`.
- Phase 2I read-only Decision Center domain-context enrichment in `docs/V3_PHASE_2I_DECISION_CONTEXT_ENRICHMENT.md`.
- Phase 2J read-only Analytics domain-context enrichment in `docs/V3_PHASE_2J_ANALYTICS_DOMAIN_ENRICHMENT.md`.
- Phase 2K read-only Copilot domain-context display in `docs/V3_PHASE_2K_COPILOT_DOMAIN_CONTEXT.md`, preserving the distinction between retrieved fixture context and grounded answers with citations.
- Decision-to-ontology linkage design for future persistent/verified linkage beyond fixture-backed reference IDs.
- Migration plan from config-backed metadata to persistent/effective-dated records.
- Tests for missing, stale, and conflicting metadata.

Dependencies: ontology foundation, decision ledger, audit lineage, analytics enrichment limitations.

Risks: creating a graph that is too generic or disconnected from operator workflows.

Completion criteria: a decision or alert can be linked to customer, SLA, lane, facility, and shipment context where data exists.

Suggested order: implement after Phase 1 because predictive and decision intelligence need business context.

Estimated complexity: High.

Phase 2 sequencing:

1. Phase 2A: design the business-domain model, graph relationships, Decision Context proposal, and read-only query patterns. No runtime behavior changes.
2. Phase 2B: add small read-only domain fixtures/config for customers, shipments, commodities, carriers, lanes, facilities, warehouses, SLA policies, operators, incidents, and replay linkage. Keep them under `docs/fixtures/v3/` until a safe read-only loader is designed.
3. Phase 2C: design the read-only graph query boundary first. The recommended implementation path is ontology-service plus in-memory YAML loading under an explicit fixture/test boundary before any endpoint is exposed. A separate graph database is deferred until query scale or traversal complexity justifies it.
4. Phase 2D: validate fixture integrity with a test-only ontology-service validator for required fields, unique IDs, references, invalid relationships, orphan entities, incident linkage, and replay linkage. No graph queries or endpoints.
5. Phase 2E: assemble validated fixtures into an internal immutable in-memory graph with safe lookup and context methods. No endpoints, persistence, or automatic runtime loading.
6. Phase 2F: expose fixture-backed read-only ontology-service domain query APIs with explicit `fixtureBacked=true`, `productionData=false`, and warning metadata.
7. Phase 2G: expose ontology-service V3 domain context through console-bff read-only proxy endpoints while preserving fixture metadata and warnings.
8. Phase 2H: add a read-only React console V3 Domain Context page that consumes the BFF domain proxy APIs and visibly preserves `fixtureBacked`, `productionData`, `source`, and warning metadata.
9. Phase 2I: enrich the Agent Decision Center `Why` panel with fixture-backed business context only when explicit decision fields such as `shipmentId`, `customerId`, `incidentId`, or `replayRunId` are present; otherwise show a no-linkage message.
10. Phase 2J: enrich Analytics with fixture-backed business/domain summary cards only when explicit analytics linkage IDs exist; otherwise show a no-linkage message.
11. Phase 2K: enrich the Copilot page with optional fixture-backed V3 domain context retrieval for shipment, customer, incident, and replay IDs, while keeping uncited answers explicitly labeled as ungrounded.
12. Phase 2L: add persistent/verified decision-to-domain linkage only where real relationship data exists, then broaden operator UI graph context while clearly labeling missing or unsupported linkages.

## Phase 3: Predictive Intelligence

Purpose: turn the RUL scaffold into governed predictive capability.

Business value: helps operators anticipate deterioration instead of reacting only after risk transitions.

Technical objective: build evaluated training, model lifecycle, model health, drift, and fallback-aware serving.

Deliverables:

- Phase 3A Predictive Intelligence strategy in `docs/V3_PHASE_3A_PREDICTIVE_INTELLIGENCE.md`, defining prediction use cases, input/output contracts, explainability principles, degraded-mode behavior, metrics, risks, and the Phase 3 roadmap without implementing models.
- Phase 3B historical prediction data contract in `docs/V3_PHASE_3B_HISTORICAL_PREDICTION_DATA_CONTRACT.md`, defining future training/inference fields, labels, freshness, feature windows, leakage-prevention rules, synthetic fixture strategy, validation rules, and implementation sequence without adding storage or APIs.
- Phase 3C synthetic prediction fixtures in `docs/fixtures/v3/prediction/` and `docs/V3_PHASE_3C_SYNTHETIC_PREDICTION_FIXTURES.md`, covering telemetry windows, risk transitions, alerts, decisions, approvals, incidents, replay runs, domain linkage, and labels without implementing models.
- Phase 3D prediction fixture validation in `docs/V3_PHASE_3D_PREDICTION_FIXTURE_VALIDATION.md`, adding isolated Python validation tooling and broken-fixture tests for the synthetic prediction CSVs.
- Phase 3E offline baseline prediction trainer in `docs/V3_PHASE_3E_BASELINE_PREDICTION_TRAINER.md`, adding a stdlib-only local trainer that validates synthetic fixtures, computes observed-rate baseline predictors, and writes non-production JSON artifacts without serving predictions.
- Phase 3F prediction artifact validation and promotion metadata in `docs/V3_PHASE_3F_PREDICTION_ARTIFACT_PROMOTION.md`, adding local artifact checks and JSON champion/challenger registry metadata without deployment or serving behavior.
- Phase 3G runtime prediction scaffold in `docs/V3_PHASE_3G_RUNTIME_PREDICTION_SCAFFOLD.md`, adding a disabled-by-default RUL-service health/status endpoint for validated baseline artifact metadata without prediction inference.
- Phase 3H feature engineering pipeline in `docs/V3_PHASE_3H_FEATURE_ENGINEERING.md`, adding deterministic reusable feature calculators and leakage validation without prediction inference or runtime serving integration.
- Phase 3I prediction inference API in `docs/V3_PHASE_3I_PREDICTION_INFERENCE_API.md`, adding disabled-by-default baseline synthetic reference inference under `/v3/predictions/infer` without changing `/predict` or decision behavior.
- Phase 3J prediction explainability in `docs/V3_PHASE_3J_PREDICTION_EXPLAINABILITY.md`, adding deterministic rule-based explanation metadata to V3 inference responses without SHAP, production attribution, or decision integration.
- Phase 3K prediction BFF proxy and console UI in `docs/V3_PHASE_3K_PREDICTION_BFF_UI.md`, adding a read-only BFF proxy and React demo page for synthetic/reference prediction inference without risk/agent/decision integration.
- Phase 3L prediction replay validation in `docs/V3_PHASE_3L_PREDICTION_REPLAY_VALIDATION.md`, adding an offline no-Docker evaluator that compares baseline artifact predictions against synthetic labels and writes non-production evaluation reports.
- Phase 3M prediction analytics and governance reporting in `docs/V3_PHASE_3M_PREDICTION_GOVERNANCE_REPORT.md`, adding a local Markdown/JSON report generator for artifact metadata, evaluation metrics, confusion summaries, promotion status, limitations, and recommended next actions.
- Phase 3 completion report and validation checklist in `docs/V3_PHASE_3_COMPLETION_REPORT.md` and `docs/V3_PHASE_3_VALIDATION_CHECKLIST.md`, formally closing the synthetic/reference predictive-intelligence foundation before Phase 4.
- Dataset builder from replay/features/outcome history.
- Evaluation split, metrics, model card, and calibration report.
- MLflow registration and promotion gates.
- Runtime model-selection policy behind explicit flags.
- Drift and fallback reporting.

Dependencies: RUL scaffold, MLflow scaffold, simulator/replay datasets, V3 ontology context.

Risks: claiming model quality without real data; breaking deterministic fallback.

Completion criteria: predictive model artifacts can be trained, evaluated, promoted, loaded, monitored, and safely bypassed.

Suggested order: after Phase 2 or in parallel with graph design once data contracts are stable.

Estimated complexity: High.

Phase 3 sequencing:

1. Phase 3A: define the Predictive Intelligence strategy and boundaries. No models, APIs, databases, ML libraries, or runtime behavior changes.
2. Phase 3B: define the historical prediction data contract for telemetry features, risk transitions, alerts, decisions, approvals, incidents, replay, domain context, labels, freshness, feature windows, and leakage prevention. No models, APIs, databases, or runtime behavior changes.
3. Phase 3C: add synthetic prediction fixtures aligned with the Phase 3B data contract for future validation and dataset-builder work. No models, APIs, databases, or runtime behavior changes.
4. Phase 3D: validate synthetic prediction fixtures for required columns, references, labels, windows, leakage-like fields, linkage consistency, and scenario coverage. No runtime behavior changes.
5. Phase 3E: train offline baseline predictors from validated synthetic fixtures and write local non-production artifacts. No runtime serving, APIs, databases, Docker requirements, or service integration.
6. Phase 3F: validate baseline artifacts and maintain local promotion metadata for champion/challenger/rollback tracking. No deployment, serving, APIs, databases, Docker changes, or service integration.
7. Phase 3G: add disabled-by-default runtime scaffold health/status for validated baseline artifacts. No inference endpoint, no Docker/database changes, and no runtime decision behavior changes.
8. Phase 3H: add deterministic reusable feature calculators and leakage validation for future prediction models. No APIs, inference, databases, Docker changes, or runtime prediction behavior changes.
9. Phase 3I: expose disabled-by-default baseline synthetic reference inference at `/v3/predictions/infer`, using validated artifacts and leakage validation. No `/predict`, risk, agent, telemetry, decision, database, or Docker behavior changes.
10. Phase 3J: add deterministic rule-based explanations to V3 prediction inference responses. No SHAP, learned attribution, `/predict`, risk, agent, telemetry, decision, database, or Docker behavior changes.
11. Phase 3K: expose V3 prediction inference through console-bff and a read-only console demo page, preserving synthetic/reference warnings and explanations. No risk, agent, telemetry, decision, database, or Docker behavior changes.
12. Phase 3L: evaluate baseline artifacts offline against synthetic labels using replay-style validation outputs. No runtime serving, risk, agent, telemetry, decision, database, or Docker behavior changes.
13. Phase 3M: generate local prediction analytics/governance reports from artifacts, promotion metadata, and Phase 3L evaluation outputs. No runtime serving, risk, agent, telemetry, decision, database, or Docker behavior changes.
14. Phase 3N: define the production prediction engine boundary behind explicit feature flags and deterministic fallback.
15. Phase 3O: broaden read-only prediction APIs only after contracts and degraded-mode behavior are stable.
16. Phase 3P: integrate predictions into decision recommendations without bypassing HITL or guardrails.
17. Phase 3Q: add analytics/explainability for prediction outcomes, business impact, model evidence, and data quality.
18. Phase 3R: use replay/simulator scenarios for prediction regression and establish validation gates, model cards, calibration reports, and release criteria.

## Phase 4: Decision Intelligence

Purpose: evolve from decision logging to business-context-aware recommendations.

Business value: helps operators understand why a response is recommended, what business impact is expected, and what approval is required.

Technical objective: enrich agent decisions with ontology, prediction, risk, audit, and policy context while preserving guardrails.

Deliverables:

- Phase 4A decision intelligence plan in `docs/V3_PHASE_4A_DECISION_INTELLIGENCE_PLAN.md`, defining how predictions, domain context, risk state, recommendation logic, human approval, audit, and guardrails should connect before runtime behavior is implemented.
- Phase 4B decision intelligence foundation in `docs/V3_PHASE_4B_DECISION_INTELLIGENCE_FOUNDATION.md`, adding internal advisory decision context, recommendation option, ranking, deterministic scoring, and explanation models inside agent-service without changing live decisions.
- Phase 4C business policies and governance in `docs/V3_PHASE_4C_BUSINESS_POLICIES_GOVERNANCE.md`, adding internal advisory business-policy evaluation, qualitative cost/impact estimation, policy-aware ranking signals, and governance explanations without changing live decisions.
- Phase 4D advisory recommendation API/BFF/UI in `docs/V3_PHASE_4D_ADVISORY_RECOMMENDATION_API_UI.md`, exposing the advisory ranking foundation through read-only V3 endpoints and a console demo page with explicit non-execution warnings.
- Phase 4E runtime advisory visibility in `docs/V3_PHASE_4E_RUNTIME_ADVISORY_INTEGRATION.md`, adding Decision Center comparison, advisory-only analytics, dry-run replay comparison, audit-separation metadata, and Phase 4 closeout without changing live decisions.
- Phase 4 completion report and validation checklist in `docs/V3_PHASE_4_COMPLETION_REPORT.md` and `docs/V3_PHASE_4_VALIDATION_CHECKLIST.md`.
- Business-impact explanation fields.
- HITL policy matrix.
- Expanded guardrail tests.
- Decision Center views for rationale, alternatives, and expected impact.

Dependencies: knowledge graph, predictive intelligence, current agent service, audit service.

Risks: over-automation, unclear accountability, or ungrounded AI influence.

Completion criteria: recommendations are explainable, policy-aware, auditable, and never bypass human control for sensitive actions.

Suggested order: after Phase 2 and early predictive signals are available.

Estimated complexity: High.

Phase 4 sequencing:

1. Phase 4A: plan decision intelligence boundaries and contracts only. No runtime behavior changes.
2. Phase 4B: add internal advisory decision context, recommendation option, ranking, deterministic scoring, and explanation foundation. No runtime decision behavior changes.
3. Phase 4C: add internal advisory business policy, governance, cost/impact, and HITL policy signals. No runtime decision behavior changes.
4. Phase 4D: expose read-only advisory recommendation API, BFF proxy, and console page with explicit non-execution labels.
5. Phase 4E: surface advisory recommendations in Decision Center comparison, Analytics, replay dry-run comparison, and audit-separation metadata. No execution or mutation.
6. Future Phase 4 work: persist advisory audit metadata separately only after schema review.
7. Future Phase 4 work: add optional disabled-by-default recommendation path only after contracts and guardrails are stable.
8. Future Phase 4 work: expand replay validation from metadata comparison to governed historical scenario evaluation.

## Phase 5: Digital Twin

Purpose: model operational scenarios before they happen.

Business value: supports training, incident rehearsal, lane planning, and what-if evaluation.

Technical objective: extend replay/simulator into scenario comparison and simulated recovery workflows.

Deliverables:

- Phase 5A Digital Twin architecture plan in `docs/V3_PHASE_5A_DIGITAL_TWIN_PLAN.md`, defining current-state twin, replay twin, future-state simulation, data contracts, API/UI proposals, risk boundaries, and Phase 5B+ sequencing without runtime behavior changes.
- Phase 5B Digital Twin data model and fictional fixture foundation in `docs/V3_PHASE_5B_DIGITAL_TWIN_DATA_MODEL.md` and `docs/fixtures/v3/digital-twin/`, covering current-state, replay, future-state, normal route, delayed route, critical recovery, and hurricane disruption examples without runtime loading.
- Phase 5C Digital Twin validation, ontology-service in-memory loader/query APIs, and console-bff proxy endpoints in `docs/V3_PHASE_5C_DIGITAL_TWIN_VALIDATION_LOADER_API.md`, preserving fixture-backed/non-production warnings and adding no frontend UI.
- Phase 5D Digital Twin console UI in `docs/V3_PHASE_5D_DIGITAL_TWIN_UI.md`, adding a read-only `V3 Digital Twin` page for shipment, lane, timeline, and replay snapshot context with visible fixture-backed/non-production warnings.
- Phase 5 completion report and validation checklist in `docs/V3_PHASE_5_COMPLETION_REPORT.md` and `docs/V3_PHASE_5_VALIDATION_CHECKLIST.md`, formally closing the fixture-backed/read-only Digital Twin foundation.
- Scenario catalog format.
- Digital twin state model for container, lane, facility, weather, and intervention assumptions.
- What-if comparison reports.
- Replay-to-digital-twin linkage.
- Regression tests for deterministic scenario output.

Dependencies: simulator, replay, ontology/knowledge graph, predictive model contracts.

Risks: confusing simulation with real operational proof.

Completion criteria: users can compare at least two deterministic scenarios and understand expected risk, decision, and recovery differences.

Suggested order: after Phase 2, and after Phase 3 data contracts are stable.

Estimated complexity: Medium to High.

Phase 5 sequencing:

1. Phase 5A: plan Digital Twin architecture, contracts, API/UI proposals, and boundaries only. No runtime behavior changes.
2. Phase 5B: add fictional twin data model documentation and fixture files under `docs/fixtures/v3/digital-twin/`; fixtures are not loaded by runtime services.
3. Phase 5C: validate fixture data, load it into an in-memory read-only ontology-service graph, and expose ontology-service/BFF query APIs with fixture warnings.
4. Phase 5D: add read-only console twin UI backed by the BFF V3 Digital Twin proxy APIs, with fixture warnings and no mutation behavior.
5. Phase 5 closeout: confirm fixture-backed/read-only boundaries, validate ontology-service, BFF, console, and no-Docker fast workflows, and document remaining production gaps.
6. Future Phase 5 work: connect replay outputs to Replay Twin views.
7. Future Phase 5 work: add deterministic future-state simulation prototype.
8. Future Phase 5 work: add twin analytics.

## Phase 6: AI Copilot 2.0

Purpose: make Copilot a governed operational assistant, not a generic chatbot.

Business value: reduces investigation time while preserving evidence, citations, and refusal behavior.

Technical objective: add structured context, source governance, query evaluation, and workflow-aware responses.

Deliverables:

- Phase 6A Context Intelligence Engine in `docs/V3_PHASE_6A_CONTEXT_INTELLIGENCE_ENGINE.md`, adding internal rule-based context orchestration, immutable context bundles, context quality scoring, fixture metadata propagation, and grounding-readiness signals without changing Copilot answer generation.
- Phase 6B Copilot runtime context integration in `docs/V3_PHASE_6B_COPILOT_RUNTIME_CONTEXT_INTEGRATION.md`, adding BFF response context metadata and a console Operational Context panel while preserving existing answer generation and ungrounded-answer behavior.
- Phase 6C Grounded Operational Copilot Briefs in `docs/V3_PHASE_6C_GROUNDED_OPERATIONAL_BRIEFS.md`, adding a deterministic, evidence-linked Operational Brief from the context bundle while preserving knowledge-service citation boundaries.
- Phase 6D Copilot 2.0 closeout and validation in `docs/V3_PHASE_6_COMPLETION_REPORT.md` and `docs/V3_PHASE_6_VALIDATION_CHECKLIST.md`.

Dependencies: knowledge graph, source corpus, BFF contract, current Copilot limitations.

Risks: hallucination, stale sources, or unsupported answers appearing authoritative.

Completion criteria: Copilot can display operational context and deterministic briefs while preserving citation-based grounded/ungrounded behavior.

Suggested order: after Phase 2; can begin evaluation corpus work earlier.

Estimated complexity: Medium to High.

Phase 6 sequencing:

1. Phase 6A: add internal context intelligence engine only. No Copilot answer changes, no LLM orchestration, no knowledge-service changes.
2. Phase 6B: wire context metadata into the Copilot BFF response and console UI for operator visibility only. Do not forward context to knowledge-service, and do not change grounded/ungrounded answer rules.
3. Phase 6C: generate a deterministic Operational Brief from the context bundle for operator visibility only. Do not change knowledge-service answers, citations, or grounded/ungrounded behavior.
4. Phase 6D: close out Phase 6 with completion and validation documentation. Do not add product capabilities.

Future Copilot work after Phase 6 should be planned separately:

- Explicit knowledge-service structured context contract.
- Retrieval/source evaluation fixtures.
- Source versioning and re-index workflow.
- Refusal policy for insufficient evidence.
- Context forwarding only after citations, refusal behavior, and fixture/synthetic warnings are preserved.

## Phase 7: Enterprise Hardening

Purpose: prepare the platform for production-like engineering review.

Business value: improves deployability, operability, security, and enterprise adoption readiness.

Technical objective: add deployment, observability, resilience, performance, and integration readiness without changing product claims prematurely.

Deliverables:

- Kubernetes deployment plan and manifests only after Docker verification stabilizes.
- OpenTelemetry traces and dashboards.
- SLO and alerting definitions.
- Secrets-management plan.
- Performance/load test plan.
- Enterprise adapter templates for TMS/WMS/ERP/IoT integrations.

Dependencies: Docker verification, stable service contracts, release checklist.

Risks: infrastructure work becoming detached from product value.

Completion criteria: V3 can be demonstrated with explicit operational evidence, known limits, and a credible path to production deployment.

Suggested order: ongoing after Phase 1; full hardening after core V3 workflows exist.

Estimated complexity: High.

## Suggested Implementation Order

1. Complete Phase 1 documentation and decision records.
2. Build Knowledge Graph & Ontology foundations.
3. Stabilize predictive data contracts and model evaluation.
4. Enrich decisions with business context and policy.
5. Expand replay/simulator into digital twin scenarios.
6. Upgrade Copilot with governed context and evaluation.
7. Harden deployment, observability, performance, and enterprise integration readiness.

## Future Ideas Appendix

These are not part of the committed V3 roadmap unless later justified:

- Full autonomous dispatch without HITL.
- Real-time optimization across all carriers and lanes.
- Marketplace for external plugins.
- Blockchain-based custody records.
- Multi-tenant SaaS billing and account management.
- Mobile app.
- Voice assistant.
- AR/VR warehouse visualization.

Each future idea must pass the V3 feature-creep boundary before entering an implementation phase.
