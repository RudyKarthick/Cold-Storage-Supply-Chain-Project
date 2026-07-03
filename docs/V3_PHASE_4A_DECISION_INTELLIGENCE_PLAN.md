# V3 Phase 4A: Decision Intelligence Plan

## Purpose

Phase 4A defines how V3 should safely evolve from showing predictions and domain context to producing business-context-aware recommendations. This is planning only. It does not implement runtime recommendation behavior.

The goal is to connect prediction signals, domain context, risk state, recommendation logic, human approval, audit, and guardrails without weakening the existing deterministic operating model.

## Current Foundations

Phase 4A builds on:

- V2/V3 agent decision ledger and guardrails,
- human-in-the-loop approval patterns,
- kill-switch behavior,
- audit lineage,
- Phase 2 fixture-backed domain context,
- Phase 3 prediction contracts, reference inference, explainability, replay validation, and governance reporting.

## Decision Intelligence Boundary

Phase 4 must treat predictions as advisory inputs. Predictions must not directly mutate risk state, execute actions, suppress alerts, or bypass approval.

Any future recommendation must be:

- explainable,
- auditable,
- policy-aware,
- reversible or reviewable where possible,
- bounded by guardrails,
- clearly labeled when based on synthetic/reference data,
- inactive by default until explicitly enabled and tested.

## Proposed Decision Context Inputs

Future recommendation logic should combine only explicit, traceable inputs:

- current risk state,
- recent risk transitions,
- deterministic RUL output,
- V3 prediction outputs and confidence,
- prediction explanations,
- domain context:
  - customer priority,
  - shipment value or criticality when available,
  - commodity sensitivity,
  - SLA policy,
  - transport lane,
  - facility or warehouse,
  - carrier;
- active alerts,
- prior operator actions,
- previous incident/replay history,
- HITL policy,
- kill-switch state,
- audit lineage.

Missing context must be represented as missing. The system must not infer customer, SLA, lane, facility, or shipment value when linkage is absent.

## Recommendation Output Contract

Future recommendation output should include:

- recommendation id,
- container/shipment/domain linkage,
- recommended action,
- risk state input,
- prediction evidence,
- business impact summary,
- confidence,
- required approval level,
- guardrail decisions,
- explanation summary,
- alternatives considered,
- audit correlation id,
- fallback status,
- synthetic/reference warning when applicable.

## Human Approval Model

Phase 4 should define a policy matrix before implementation:

| Condition | Default handling |
| --- | --- |
| Critical risk with low business impact | Recommend operator review |
| Critical risk with high-priority customer/SLA | Require human approval before action |
| Low confidence prediction | Recommend observation, not action |
| Missing domain context | Require conservative review |
| Kill switch enabled | Block new autonomous proposals |
| Guardrail violation | Suppress recommendation and audit reason |

Human approval must remain explicit for sensitive actions. Phase 4 must not silently convert prediction scores into automated actions.

## Guardrails

Future recommendation logic must preserve:

- kill switch,
- human-in-the-loop gates,
- prompt-injection guardrails,
- tool allow-lists,
- loop breakers,
- deterministic fallback.

Guardrail results must be included in recommendation details and audit events.

## Audit and Explainability

Every future recommendation should be audit-ready:

- input snapshot identifiers,
- prediction artifact version,
- domain context source,
- risk state source,
- guardrail outcomes,
- approval decision,
- final action or suppression,
- explanation text,
- operator identity when applicable.

Explanations should distinguish:

- deterministic risk reasons,
- prediction evidence,
- business/domain context,
- policy/HITL reasons,
- guardrail reasons.

## Safe Implementation Sequence

1. Phase 4A: planning only.
2. Phase 4B: decision context contract and DTOs only, no behavior changes.
3. Phase 4C: read-only recommendation preview using fixture/mock inputs.
4. Phase 4D: BFF/UI preview panel, clearly disabled for runtime action.
5. Phase 4E: guardrail and HITL policy matrix tests.
6. Phase 4F: audit event design for recommendations.
7. Phase 4G: optional disabled-by-default recommendation service path.
8. Phase 4H: replay validation for recommendation scenarios.

## Risks

- Over-automation from weak prediction evidence.
- Operator over-trust in synthetic/reference predictions.
- Recommendations that hide missing context.
- Business rules leaking into risk evaluation unintentionally.
- Audit trails that omit why a recommendation was suppressed.
- UI presenting preview recommendations as real operational actions.

## Acceptance Criteria for Future Phase 4 Implementation

Future implementation should not proceed until:

- the decision context contract is reviewed,
- missing-context behavior is explicit,
- guardrail outcomes are part of the response,
- HITL policy is documented and tested,
- audit fields are defined,
- prediction warnings remain visible,
- no runtime action is enabled by default.

## Non-Goals

Phase 4A does not:

- implement recommendation logic,
- change agent decision generation,
- change risk evaluation,
- change RUL prediction,
- change telemetry schemas,
- add databases,
- modify Docker,
- execute actions,
- claim production decision intelligence.
