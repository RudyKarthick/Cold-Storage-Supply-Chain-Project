# V3 Phase 2I Decision Context Enrichment

Status: implemented as a read-only frontend enrichment. This does not change agent, risk, RUL, telemetry, guardrail, or ontology behavior.

## Purpose

Phase 2I connects the existing Agent Decision Center to the V3 fixture-backed domain context APIs when a decision record already exposes explicit linkage fields.

The goal is to show how future recommendations can be reviewed with business context without inventing domain relationships or modifying decision generation.

## Implemented UI Behavior

The Agent Decision Center `Why` panel now includes a read-only `Business Context` section.

When a decision contains one or more explicit linkage fields, the console may load:

- `shipmentId` through `GET /api/bff/v3/domain/shipments/{shipmentId}/context`
- `customerId` through `GET /api/bff/v3/domain/customers/{customerId}/impact`
- `incidentId` through `GET /api/bff/v3/domain/incidents/{incidentId}/timeline`
- `replayRunId` through `GET /api/bff/v3/domain/replay-runs/{replayRunId}/incident-context`

When no supported linkage exists, the panel displays:

> No domain linkage available for this decision yet.

## Linkage Rules

Only explicit decision fields are used:

- `shipmentId`
- `customerId`
- `incidentId`
- `replayRunId`

The console does not infer customer, shipment, incident, or replay context from unrelated fields. Container-only lookup is deferred unless a future verified fixture or API mapping exists.

## Metadata Boundary

Every loaded business-context card preserves the V3 metadata returned by the domain APIs:

- `fixtureBacked`
- `productionData`
- `source`
- `warning`

The UI labels the context as fixture-backed reference data and not production customer data.

## Error Handling

The Decision Center handles:

- Missing linkage fields.
- Context loading state.
- `404` fixture ID not found.
- `503` V3 domain context unavailable.
- Generic request failures.

Errors are displayed inline inside the expanded decision details. Stack traces are not shown.

## Mock API Support

Mock API data includes representative explicit linkage fields on a mock decision so no-Docker frontend testing can demonstrate the enrichment path.

This mock linkage is local development data only. It does not prove backend persistence, production data quality, or real customer integrations.

## Boundaries

- Read-only only.
- No mutation actions.
- No backend code changes in this phase.
- No event schema changes.
- No agent decision-generation changes.
- No risk/RUL/telemetry behavior changes.
- No invented linkage if the decision record lacks supported IDs.

## Tests

Frontend tests cover:

- Decision with linkage shows business context.
- Decision without linkage shows the no-linkage message.
- Fixture metadata and warning are visible.
- Missing fixture IDs render a clean `404` state.
- Unavailable V3 context renders a clean unavailable state.
- Existing Decision Center table and `Why` behavior still pass.
