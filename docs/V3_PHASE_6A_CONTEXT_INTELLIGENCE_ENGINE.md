# V3 Phase 6A: Copilot Context Intelligence Engine

Status: implemented as an internal console-bff context orchestration foundation.

## Purpose

Phase 6A adds a reusable Context Intelligence Engine for future Copilot 2.0 work. The engine assembles operational context before any future answer-generation step.

This is not a new Copilot answer generator. It does not call LLMs, does not modify knowledge-service behavior, does not change prompt handling, and does not remove the existing grounded/ungrounded safeguards.

## What Was Added

The implementation lives inside `console-bff` under:

```text
console-bff/src/main/java/com/cco/bff/service/context/
```

It adds:

- rule-based intent classification,
- immutable context bundle model,
- context sections for knowledge, prediction, decision, domain, Digital Twin, and replay context,
- context quality metadata,
- missing-context tracking,
- fixture/non-production metadata propagation,
- grounding-readiness scoring,
- validation that prevents executable recommendation context from being treated as safe Copilot context.

## Intent Classification

The engine supports rule-based intent types:

- `SHIPMENT_INQUIRY`
- `INCIDENT_INVESTIGATION`
- `PREDICTION_REQUEST`
- `RECOMMENDATION_REQUEST`
- `REPLAY_ANALYSIS`
- `FACILITY_INQUIRY`
- `LANE_INQUIRY`
- `CUSTOMER_INQUIRY`
- `GENERAL_KNOWLEDGE`

No AI classifier is used.

## Context Bundle

The context bundle contains:

- knowledge context,
- prediction context,
- decision context,
- domain context,
- Digital Twin context,
- replay context,
- metadata,
- missing context,
- warnings,
- context quality.

The knowledge section records retrieval readiness from the operator query. It does not call `knowledge-service` and does not generate an answer.

## Context Quality

The engine calculates:

- coverage score,
- missing sections,
- data freshness status,
- fixture-backed context indicators,
- production-data indicators,
- grounding readiness.

Grounding readiness means the gathered context is structurally ready for future grounded answer generation. It is not a claim that the current Copilot answer is grounded. The existing UI and BFF grounding safeguards remain based on knowledge-service citations/sources.

## Service Availability Behavior

The engine treats upstream failures as missing context rather than fatal answer-flow errors. It gracefully reports unavailable sections for:

- prediction context,
- decision context,
- domain context,
- Digital Twin context,
- replay context.

Fixture metadata from V3 domain and Digital Twin APIs is preserved in the context sections and warnings.

## Boundaries

Phase 6A does not:

- change `POST /api/bff/copilot/ask`,
- change knowledge-service,
- call external LLMs,
- add prompt engineering,
- add databases,
- modify Docker,
- add frontend behavior,
- remove grounded/ungrounded safeguards,
- make ungrounded answers look grounded,
- execute recommendations or mutate decisions.

## Tests

Covered by:

```text
console-bff/src/test/java/com/cco/bff/service/context/CopilotContextIntelligenceEngineTest.java
```

The tests cover:

- intent classification,
- context assembly,
- missing context,
- unavailable services,
- fixture metadata propagation,
- coverage score,
- grounding readiness,
- executable recommendation rejection.

## Validation

Validated with:

```bash
mvn -pl console-bff -am test
mvn test
cd web/console && npm run test:run
./scripts/test-fast.sh
```

## Future Use

Future Phase 6 work may wire this engine into Copilot request flows only after:

- a structured knowledge-service context contract exists,
- grounded-answer behavior is explicitly tested,
- citations/sources remain the authority for grounded responses,
- fixture-backed and synthetic context remains visibly labeled.
