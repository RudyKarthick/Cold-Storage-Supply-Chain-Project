# V3 Phase 6 Validation Checklist

Status: closeout checklist for Copilot 2.0.

## Scope

This checklist validates that Phase 6 is complete without introducing new product capabilities beyond the approved Copilot 2.0 context and brief work.

## Functional Checklist

| Area | Expected Result | Status |
| --- | --- | --- |
| Context Intelligence Engine | Context bundle assembles knowledge, prediction, decision, domain, Digital Twin, replay, metadata, missing context, warnings, and quality signals | Complete |
| Intent classification | Intent detection remains rule-based only | Complete |
| Runtime Context Integration | `POST /api/bff/copilot/ask` includes context metadata beside the knowledge-service answer | Complete |
| Operational Context Panel | React Copilot page shows detected intent, coverage, missing context, grounding readiness, section status, and fixture metadata | Complete |
| Coverage scoring | Context coverage score is visible in BFF response and UI | Complete |
| Grounding readiness | Readiness signal is visible and does not override citation-based grounding | Complete |
| Missing context handling | Missing/unavailable context is displayed without failing the answer flow | Complete |
| Fixture metadata propagation | Fixture-backed and production-data metadata are preserved in response and UI | Complete |
| Operational Brief generation | Brief is deterministic, template/rule-based, evidence-linked, and read-only | Complete |
| Grounded/Ungrounded preservation | Uncited knowledge-service answers remain labeled `Ungrounded` | Complete |
| Mock no-ID behavior | No operational IDs results in low coverage, missing context, no evidence chips, and ungrounded/limited state | Complete |
| Mock invalid-ID behavior | Unknown fixture IDs return unresolved/not-found state and never fall back to default fixture data | Complete |
| Mock partial-context behavior | Shipment-only context shows partial coverage and explicitly lists missing customer, incident, and replay context | Complete |

## Boundary Checklist

| Boundary | Required State | Status |
| --- | --- | --- |
| External LLMs | No external LLM calls added | Preserved |
| Prompt orchestration | No prompt engineering or prompt routing added | Preserved |
| Production RAG claim | No production RAG claim introduced | Preserved |
| Knowledge service | Existing knowledge-service behavior unchanged | Preserved |
| Forwarded request | BFF still forwards only `query` and `topK` to knowledge-service | Preserved |
| Ungrounded answers | Operational context and brief do not make uncited answers grounded | Preserved |
| Brief generation | Deterministic and rule-based only | Preserved |
| Mutation endpoints | None added | Preserved |
| Runtime decisions | No risk/RUL/agent/decision behavior changed | Preserved |
| Persistence | No database or persistence changes added | Preserved |
| Docker | No Docker changes added | Preserved |

## Validation Commands

Run from the repository root unless noted.

| Command | Purpose | Result |
| --- | --- | --- |
| `mvn test` | Full Java/Spring unit and contract validation | Passed on 2026-07-03 |
| `cd web/console && npm run test:run` | React component and client tests | Passed on 2026-07-03 |
| `./scripts/test-fast.sh` | Full no-Docker fast workflow | Passed on 2026-07-03 |

## Manual UI Checks

When running the console locally, verify:

- Copilot question form still renders.
- Optional context IDs still render.
- `Operational Context` panel renders after an answer.
- `Operational Brief` panel renders when BFF returns brief fields.
- Operational Brief evidence chips are visible.
- Fixture/non-production warnings remain visible.
- Answers without citations remain labeled `Ungrounded`.
- The brief appears as operational context, not as the Copilot answer.
- No-ID mock Copilot requests show low coverage and missing context.
- Bad-ID mock Copilot requests show unresolved/not-found state instead of default fixture-backed context.
- Operational Brief evidence chips appear only for resolved context IDs.

## Known Limitations

- Operational Brief quality depends on available context IDs and upstream read-only context availability.
- Fixture-backed context remains reference data only.
- The brief does not validate real production facts.
- The brief is not source citation, production RAG, SHAP, model attribution, or LLM reasoning.

## Phase 6 Verdict

Phase 6 is complete. All validation commands passed on 2026-07-03, and the boundaries above remain preserved.
