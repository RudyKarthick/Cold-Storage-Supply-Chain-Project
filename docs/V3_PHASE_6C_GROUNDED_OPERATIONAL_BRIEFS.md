# V3 Phase 6C: Grounded Operational Copilot Briefs

Status: implemented as read-only BFF/UI enrichment.

## Purpose

Phase 6C adds a deterministic Operational Brief beside the existing Copilot answer. The brief is built from the Phase 6A/6B context bundle and is intended to help an operator quickly understand what operational evidence was available for the question.

This is not LLM generation, prompt orchestration, production RAG, or answer substitution.

## What Was Added

- `console-bff` now includes an internal `OperationalBriefComposer`.
- `POST /api/bff/copilot/ask` now adds these response fields:
  - `operationalBrief`
  - `operationalBriefAvailable`
  - `operationalBriefWarnings`
  - `operationalBriefEvidence`
  - `operationalBriefLimitations`
- The React Copilot page now shows an `Operational Brief` panel with:
  - Situation Summary
  - Risk / Prediction Summary
  - Decision / Advisory Summary
  - Digital Twin Summary
  - Replay / Incident Summary
  - Missing Context
  - Operator Review Notes
  - Limitations
  - Evidence chips
  - fixture/non-production warnings

## Deterministic Brief Rules

The composer uses fixed templates and rule-based section selection. It does not call knowledge-service, does not call an LLM, and does not perform prompt engineering.

Evidence references are extracted from existing context bundle data where available, including:

- `shipmentId`
- `customerId`
- `incidentId`
- `replayRunId`
- `laneId`
- `facilityId`
- `replaySnapshotId`
- prediction target names
- advisory recommendation identifiers
- policy identifiers

## Grounding Boundary

The existing knowledge-service answer remains unchanged. The BFF still forwards only `query` and `topK` to knowledge-service.

An answer without knowledge-service citations remains labeled `Ungrounded`, even if the Operational Brief contains useful context. The brief is displayed as structured operational context, not as grounded answer evidence.

## Mock-Mode Correctness

Console mock mode must behave like a constrained local simulation, not a perfect back end:

- No supplied V3 domain IDs produces low coverage, missing-context entries, no operational evidence chips, and an ungrounded answer when no mock citations are returned.
- Unknown IDs produce unresolved/not-found state instead of falling back to default fixture data.
- Shipment-only context is partial and must list missing customer, incident, and replay context.
- Full valid fixture IDs may show high coverage, but still carry fixture-backed/non-production warnings.
- Operational Brief evidence is emitted only for IDs that were actually supplied and resolved.
- `Not requested`, `Not resolved`, `Partial`, and `Available` labels are preferred over ambiguous `LIMITED` wording in the UI.

## Safety Boundaries

- Read-only only.
- No mutation endpoints.
- No decision, risk, RUL, telemetry, agent, replay, or Digital Twin behavior changes.
- No production RAG claim.
- No production customer-data claim.
- No action execution.
- No audit or decision history mutation.

## Limitations

- The brief quality depends on available context identifiers and service availability.
- Fixture-backed context remains `productionData=false`.
- The brief is not a substitute for source citations.
- The brief is not model attribution or AI reasoning.

## Validation

Validated with:

- `mvn -pl console-bff -am test`
- `cd web/console && npm run test:run`
- `cd web/console && npm run build`

The full no-Docker workflow remains covered by `./scripts/test-fast.sh`.
