# V3 Phase 6B: Copilot Runtime Context Integration

Status: implemented as a read-only BFF/console integration.

## Purpose

Phase 6B wires the Phase 6A Context Intelligence Engine into the existing
`POST /api/bff/copilot/ask` response so operators can see operational context
beside the Copilot answer.

This does not change answer generation. The BFF still forwards only the
knowledge-service-compatible request fields, `query` and `topK`, to
knowledge-service. Operational context is assembled for visibility and review
only.

## Response Additions

The BFF now adds the following fields to Copilot responses:

- `detectedIntent`
- `contextBundleSummary`
- `coverageScore`
- `missingContext`
- `groundingReadiness`
- `fixtureMetadata`
- `contextWarnings`

The existing `contextEnrichment` field remains as a compatibility wrapper for
older console and contract tests.

## Context Inputs

The context engine reads optional IDs already accepted by the Copilot request:

- `containerId`
- `shipmentId`
- `customerId`
- `incidentId`
- `replayRunId`
- `laneId` or `transportLaneId`
- `facilityId`
- `warehouseId`
- `slaPolicyId`

Only explicit IDs are used. The BFF does not infer domain linkage.

## Grounding Boundary

Operational context does not make an answer grounded.

The console still labels an answer as `Ungrounded` when knowledge-service
returns an answer without citations, sources, or cited chunks. Fixture-backed
context can help an operator inspect related business state, but it is not RAG
evidence.

## Console Behavior

The Copilot page now displays an `Operational Context` panel with:

- detected intent,
- coverage score,
- grounding readiness,
- missing context,
- fixture/non-production metadata,
- context warnings,
- per-section status for knowledge, prediction, decision, domain, Digital Twin,
  and replay context.

The existing answer, source list, insufficient-context message, and ungrounded
warning remain unchanged.

## Safety Boundaries

Phase 6B does not:

- modify knowledge-service behavior,
- call external LLMs,
- add prompt orchestration,
- add databases,
- modify Docker,
- mutate operational data,
- change risk, RUL, agent, decision, replay, or telemetry behavior,
- claim production RAG.

## Validation

Validation covers:

- BFF response includes context metadata,
- ungrounded answers remain ungrounded,
- missing context appears in the response,
- fixture metadata and warnings are preserved,
- unavailable context is handled without breaking answer flow,
- console renders the Operational Context panel,
- console preserves the existing ungrounded warning.

No production customer data is used. Fixture-backed context remains explicitly
marked as non-production reference data.
