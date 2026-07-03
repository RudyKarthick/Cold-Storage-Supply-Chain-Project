# V3 Phase 2K: Copilot Domain Context

Status: implemented as a read-only console enrichment slice.

## Purpose

Phase 2K lets an operator retrieve fixture-backed V3 business-domain context while asking a Copilot question. The context is displayed alongside the answer so the operator can see related shipment, customer, incident, or replay reference data.

This is not production RAG. It does not change `knowledge-service`, does not create new LLM behavior, and does not make an uncited answer grounded.

## Scope

The React Copilot page now accepts optional V3 domain IDs:

- `shipmentId`
- `customerId`
- `incidentId`
- `replayRunId`

When provided, the console fetches the existing BFF V3 domain context endpoints:

- `GET /api/bff/v3/domain/shipments/{shipmentId}/context`
- `GET /api/bff/v3/domain/customers/{customerId}/impact`
- `GET /api/bff/v3/domain/incidents/{incidentId}/timeline`
- `GET /api/bff/v3/domain/replay-runs/{replayRunId}/incident-context`

The retrieved context is shown in a `Retrieved Domain Context` section.

## Grounding Boundary

The Copilot answer remains grounded only when `knowledge-service` returns citations, sources, or cited chunks. Retrieved V3 domain context is evidence that reference data was fetched, but it is not treated as a citation for the generated answer.

If the Copilot answer has no citations, the UI continues to label it `Ungrounded` and shows the existing warning.

## Fixture Metadata

Every displayed V3 domain context card preserves the metadata returned by the domain APIs:

- `fixtureBacked`
- `source`
- `productionData`
- `warning`

The UI explicitly states that V3 domain context is fixture-backed reference data and does not represent production customer data.

## Error Handling

The console handles:

- no V3 IDs provided
- loading states
- missing fixture IDs with a clean not-found message
- ontology/BFF unavailability with a clean unavailable message
- generic lookup failure

No internal stack traces are exposed.

## Mock API Support

No-Docker mock API mode can return representative V3 domain context for local Copilot testing. This remains frontend/mock behavior and does not imply backend service availability or production RAG capability.

## Tests

Frontend tests cover:

- optional V3 domain fields rendering
- retrieval of shipment, customer, incident, and replay context
- fixture warning visibility
- uncited Copilot answers remaining `Ungrounded`
- missing fixture ID handling
- unavailable domain context handling

## Runtime Boundaries

Phase 2K does not:

- modify `knowledge-service`
- change BFF Copilot request/response behavior
- change RUL, risk, telemetry, agent, or guardrail behavior
- create or infer domain linkage
- claim production customer or shipment data
- claim production-grade RAG grounding

Future work may add an explicit structured context contract to the Copilot backend, but only after the grounding semantics and source-citation behavior are designed and tested.
