# V3 Phase 4C: Business Policies and Governance

Status: implemented as an internal advisory foundation only.

This phase extends the Phase 4B decision intelligence foundation with deterministic business policy evaluation. It prepares future recommendation-preview work, but it does not change live agent decisions, execute actions, mutate decision ledger rows, call LLMs, add storage, or modify Docker.

## Purpose

Phase 4B can rank advisory recommendation options from risk, prediction, domain, and guardrail context. Phase 4C adds the policy layer that explains why some options should be promoted, downgraded, blocked, or forced through human review.

The policy layer is intentionally qualitative. It uses `LOW`, `MEDIUM`, and `HIGH` categories for operational cost and business impact. It does not invent dollar values or claim production optimization.

## Added Components

The following internal domain objects/classes were added under `agent-service`:

- `BusinessPolicy`
- `PolicyType`
- `BusinessPolicyEvaluator`
- `BusinessPolicyEvaluation`
- `CostImpactEstimator`
- `CostImpactEstimate`
- `BusinessImpactCategory`

The existing `DeterministicRecommendationScorer` now consumes the policy evaluation output when ranking advisory options.

## Supported Policies

| Policy | Purpose | Effect |
| --- | --- | --- |
| Customer priority policy | Gives higher urgency to high or critical priority customers | Raises advisory score and explanation priority |
| SLA urgency policy | Gives higher urgency when an SLA is at risk | Raises advisory score and records SLA-driven rationale |
| Commodity sensitivity policy | Gives higher priority to sensitive commodities | Raises advisory score and business-impact explanation |
| Pharma/HITL policy | Requires human-in-the-loop review for pharmaceutical context | Marks HITL required and favors options that surface approval |
| Weather/disruption placeholder policy | Represents future lane/weather disruption context | Downgrades certainty and marks review required |
| Guardrail blocking policy | Prevents guardrail-blocked options from being considered executable | Downgrades and clearly marks non-executable status |

## Scoring Boundary

Policy signals affect advisory ranking only. They do not:

- create agent decisions,
- publish actions,
- approve actions,
- mutate existing decisions,
- change guardrail logic,
- change risk or RUL behavior,
- call external services,
- call LLMs.

Guardrail-blocked actions remain non-executable even if they would otherwise have strong business urgency.

## Explanation Behavior

Recommendation explanations now include:

- which business policy signals influenced ranking,
- whether HITL is required by context or policy,
- why guardrail-blocked actions are downgraded,
- cost and impact categories,
- advisory/non-executing status.

This is deterministic explanation logic, not model attribution.

## Tests

`BusinessPolicyGovernanceTest` verifies:

- pharmaceutical shipment context requires HITL,
- high-priority customer context increases urgency,
- SLA-risk context increases ranking,
- guardrail policy blocks and downgrades non-executable options,
- high-cost options are penalized,
- explanations include policy factors.

Existing Phase 4B scorer tests continue to verify advisory ranking, missing evidence, HITL surfacing, guardrail blocking, and malformed input rejection.

## Limitations

- Policies are internal Java objects, not persisted rule definitions.
- Weather/disruption handling is a placeholder signal only.
- No production customer policy integration exists.
- No approval workflow changes are made.
- No recommendation preview endpoint exists yet.

## Future Use

Future Phase 4 slices may expose read-only recommendation previews from fixture or mock inputs. Any future integration with live agent decisions must preserve HITL, guardrails, auditability, and disabled-by-default rollout controls.
