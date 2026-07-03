# agent-service

V1 MVP autonomous decision service for the governed `Act` phase.

The service consumes `reefer.risk.state`, retrieves grounding from `knowledge-service`, evaluates a risk signal through deterministic rules and optional LLM reasoning, and either:

- suppresses the action with a decision log,
- defers to a human approval queue for sensitive/high-confidence-gated cases, or
- publishes an allow-listed proposed action to `agent.actions.proposed`.

## Implemented V1 Behavior

- Kill switch check before any autonomous proposal.
- Prompt-injection boundary that wraps live risk fields as untrusted data.
- Grounding adapter for `knowledge-service`.
- Reasoning orchestrator with deterministic fallback behavior.
- Human-in-the-loop gate for sensitive cargo.
- TMS action allow-list.
- Loop breaker/debounce storage for repeat actions.
- Decision ledger persistence.
- Kafka publishing for proposed actions and decision logs.
- Read-only paginated decision ledger endpoint.
- Approval and kill-switch REST endpoints.

## Decision Ledger Query

`GET /agent/decisions` returns existing ledger rows without changing decision generation behavior.

Supported query parameters:

- `containerId`
- `outcome` or `status` (`PROPOSE`, `SUPPRESS`, `DEFER_TO_HUMAN`)
- `source` (`RULES`, `LLM`)
- `from` and `to` ISO-8601 timestamps matched against decision time
- `page` and `size`

The response includes only fields persisted in the existing ledger: decision ID, container ID,
outcome, source, confidence, reason, proposed action JSON, guardrail JSON, decision time, and a
derived `humanApprovalRequired` flag for `DEFER_TO_HUMAN` decisions.

## V3 Decision Intelligence Foundation

V3 adds an internal advisory-only decision intelligence foundation under
`com.cco.agent.domain.decisionintelligence`.

It includes decision context, recommendation option, ranking, deterministic scoring, and explanation
models for future recommendation-preview work. This foundation is not wired into `AgentDecisionService`,
does not execute actions, does not mutate existing decisions, does not call LLMs or external systems,
and does not make V3 predictions influence live decisions.

The scorer ranks advisory options using deterministic factors such as risk severity, SLA risk, customer
priority, commodity sensitivity, prediction evidence, feasibility, guardrail status, HITL requirement,
and operational cost. Guardrail-blocked options are marked as blocked and cannot be treated as executable.

V3 also adds an internal business-policy governance layer for future recommendation-preview work. It
evaluates customer priority, SLA urgency, commodity sensitivity, pharmaceutical/HITL requirements,
weather/disruption placeholders, guardrail blocking, and qualitative cost/impact categories. These policy
signals only affect advisory ranking in the isolated foundation; they do not change live agent decisions,
execute actions, mutate the decision ledger, or call LLMs/external systems.

`POST /v3/decision-intelligence/recommendations` exposes this foundation as a V3 advisory-only
recommendation endpoint. It ranks supplied or default advisory options and returns score, rank,
confidence, policy factors, guardrail/HITL status, qualitative cost/impact, explanation, limitations,
`advisoryOnly=true`, `executable=false`, and a warning that no live actions are triggered. It does not
wire recommendations into `AgentDecisionService` or mutate existing decisions.

The V3 response also includes audit-separation metadata such as
`auditSeparationPreserved=true` and `auditRecordType=ADVISORY_RECOMMENDATION_METADATA_ONLY`.
This documents that advisory recommendation metadata is separate from actual executed decision
records. It does not add persistent advisory audit storage yet.

## Verified By Tests

- `AgentDecisionServiceTest`
- `DeterministicRulesTest`
- `ReasoningOrchestratorTest`
- `DecisionLedgerQueryServiceTest`
- `V3RecommendationControllerTest`
- `DeterministicRecommendationScorerTest`
- `BusinessPolicyGovernanceTest`
- guardrail unit tests for kill switch, HITL, loop breaker, prompt-injection guard, and allow-list
- `AgentPipelineIT` when Docker/Testcontainers is available

Run unit tests from the repository root:

```bash
mvn -pl agent-service -am test
```

Run full service verification with Docker available:

```bash
mvn -pl agent-service -am verify
```

## Known V1 Limitations

- The local LLM path depends on Ollama availability and local machine resources.
- The deterministic rules path is the safety fallback for the MVP; it is not a corridor-level optimizer.
- Human approval is implemented at service/API level, but production RBAC policy depth belongs in V2.
- Decision log browsing is read-only and limited to persisted ledger fields; audit-lineage joins and richer search remain V2 follow-up work.

## Deferred To V2+

- Corridor-level multi-load optimization.
- Cost-aware dispatch slot allocation.
- Full production rate-limit dashboards and SRE paging workflow.
- Deeper rollback/cancel workflows beyond the TMS integration boundary already present.
