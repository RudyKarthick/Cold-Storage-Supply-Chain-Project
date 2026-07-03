# V3 Phase 4 Batch 1: Decision Intelligence Foundation

## Purpose

This phase adds an internal advisory decision-intelligence foundation for future recommendation ranking. It creates models and deterministic scoring logic that can evaluate recommendation options from decision context, but it does not change live agent decisions or execute actions.

## What Was Added

Agent-service now contains an isolated package:

`com.cco.agent.domain.decisionintelligence`

It includes:

- `DecisionContext`
- `PredictionSummary`
- `DomainContextSummary`
- `RiskStateSummary`
- `ShipmentContextSummary`
- `OperationalConstraints`
- `RecommendationOption`
- `RecommendationRanking`
- `RankedRecommendation`
- deterministic enum types for priority, sensitivity, risk, cost, feasibility, and guardrail status
- `DeterministicRecommendationScorer`
- `RecommendationExplanationBuilder`

## Decision Context Model

The internal context model captures:

- prediction summary,
- domain context summary,
- risk state summary,
- shipment/customer/SLA context,
- commodity sensitivity,
- operational constraints,
- guardrail status,
- HITL requirement.

Missing context must remain explicit. Future implementations must not infer customer, shipment, SLA, lane, facility, or business value when linkage is absent.

## Recommendation Option Model

Recommendation options capture:

- action type,
- action label,
- expected benefit,
- risk reduction rationale,
- operational cost category,
- feasibility status,
- guardrail status,
- whether human approval is required,
- explanation summary,
- advisory-only status.

Recommendation options are rejected if they imply execution or are not explicitly advisory-only.

## Ranking Model

Rankings capture:

- score,
- rank,
- ranking factors,
- confidence,
- limitations.

The model is internal only. It is not exposed through a REST endpoint and does not mutate decision ledger rows.

## Deterministic Scoring

The scorer is rule-based and does not call LLMs or external systems.

It prioritizes:

- critical risk,
- SLA risk,
- high customer priority,
- high commodity sensitivity,
- available prediction evidence,
- feasible actions,
- low operational cost,
- guardrail-allowed advisory options,
- options that surface required human approval.

It penalizes:

- guardrail blocks,
- infeasible options,
- low or missing prediction evidence,
- missing domain context,
- high operational cost,
- missing operational evidence,
- options that do not surface HITL requirements.

Guardrail-blocked options can be ranked for visibility, but they are marked as blocked and cannot be treated as executable.

## Explanation Builder

Explanations state:

- why an option was ranked,
- which factors contributed,
- which limitations reduced confidence,
- whether human approval is required,
- whether guardrails block the option,
- that the recommendation is advisory only and no action is executed.

## Boundaries

This phase does not:

- change `AgentDecisionService`,
- change risk evaluation,
- change RUL prediction,
- integrate V3 predictions into live decisions,
- execute actions,
- mutate decision ledger data,
- add databases,
- modify Docker,
- add LLM dependencies,
- bypass HITL, guardrails, kill switch, or audit boundaries.

## Tests

`DeterministicRecommendationScorerTest` covers:

- critical/high-priority shipment ranking,
- guardrail-blocked option handling,
- lower confidence when prediction evidence is missing,
- HITL-required context surfacing,
- explanations with ranking factors,
- malformed context rejection,
- prevention of execution-implying recommendations.

Run:

```bash
mvn -pl agent-service -am test
```

## Future Work

Future Phase 4 work may add:

- read-only recommendation preview APIs,
- BFF/UI preview panels,
- policy matrix tests,
- recommendation audit event design,
- replay validation for recommendation scenarios.

Those future slices must remain disabled/read-only until guardrails, HITL policy, and audit behavior are explicitly reviewed.
