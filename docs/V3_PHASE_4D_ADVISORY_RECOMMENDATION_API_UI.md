# V3 Phase 4D: Advisory Recommendation API, BFF Proxy, and Console UI

Status: implemented as a read-only advisory demo/review surface.

This phase exposes the Phase 4B/4C internal decision intelligence foundation through a safe V3 endpoint, BFF proxy, and React console page. It does not change live agent decision behavior, execute actions, mutate decisions, call LLMs, add databases, modify Docker, or integrate recommendations into the risk/agent execution path.

## Added Endpoints

### agent-service

`POST /v3/decision-intelligence/recommendations`

The endpoint accepts a decision context payload and optional recommendation options. If no options are supplied, it evaluates safe default advisory options such as operator notification and continued monitoring.

The response includes:

- ranked recommendation options,
- score, rank, confidence,
- policy factors,
- policies,
- guardrail status,
- HITL requirement,
- qualitative cost/impact estimate,
- explanation,
- limitations,
- `advisoryOnly=true`,
- `executable=false`,
- warning that no live actions are triggered.

Invalid payloads return a clean `400` response. Options that imply execution are rejected.

### console-bff

`POST /api/bff/v3/decision-intelligence/recommendations`

The BFF forwards the request to agent-service and preserves advisory warnings and metadata. If agent-service is unavailable, it returns a clean `503` response with `advisoryOnly=true`, `executable=false`, and an empty recommendation list.

## Console UI

The React console adds a `V3 Recommendations` page.

The page provides:

- editable sample JSON decision context,
- run recommendation button,
- ranked recommendation cards,
- score and confidence,
- HITL indicator,
- guardrail status,
- cost/impact estimate,
- policy factors,
- explanation/why section,
- limitations,
- visible advisory-only warning.

`VITE_API_MODE=mock` returns representative advisory recommendation data for no-Docker browser testing.

## Safety Boundary

This phase does not:

- execute actions,
- mutate existing decisions,
- change `AgentDecisionService`,
- change risk evaluation,
- change RUL behavior,
- modify event schemas,
- add persistence,
- call LLMs,
- change guardrail or kill-switch behavior.

All recommendation outputs are advisory and non-executing.

## Validation

Agent-service tests cover:

- successful advisory recommendation,
- guardrail-blocked recommendation remains non-executable,
- HITL surfaced,
- invalid payload handled cleanly,
- no execution implied.

BFF tests cover:

- proxy success,
- upstream bad request forwarding,
- unavailable agent-service fallback.

Frontend tests cover:

- page rendering,
- recommendation display,
- advisory warning,
- HITL and guardrail display,
- error state.

## Future Work

Future Phase 4 work may add read-only recommendation previews linked to fixture-backed decisions or replay scenarios. Any future runtime integration must be disabled by default and must preserve HITL, guardrails, kill switch, audit, and non-execution boundaries until explicitly approved.
