# V3 Phase 2J Analytics Domain Enrichment

Status: implemented as a read-only frontend enrichment. This does not change analytics backend aggregation behavior.

## Purpose

Phase 2J lets the Analytics page display fixture-backed V3 business context when explicit domain linkage is available in the analytics summary.

The goal is to demonstrate how future operational analytics could connect decision KPIs to customer impact, shipment/SLA context, incident timelines, and replay evidence without claiming production domain data.

## Implemented UI Behavior

The Analytics page now includes a `Domain Analytics Context` section.

When the analytics summary includes `v3DomainContextLinkage`, the console may load:

- Customer impact summary from `GET /api/bff/v3/domain/customers/{customerId}/impact`
- Shipment/SLA context from `GET /api/bff/v3/domain/shipments/{shipmentId}/context`
- Incident timeline summary from `GET /api/bff/v3/domain/incidents/{incidentId}/timeline`
- Replay-linked incident summary from `GET /api/bff/v3/domain/replay-runs/{replayRunId}/incident-context`

When no supported linkage exists, the page displays:

> No V3 domain linkage available for analytics yet.

## Linkage Rules

The console only uses explicit analytics linkage fields:

- `shipmentId`
- `customerId`
- `incidentId`
- `replayRunId`

The page does not infer linkage from decision counts, outcome names, container IDs, customer-priority labels, or other aggregate fields.

## Metadata Boundary

Every loaded card preserves and displays the V3 domain metadata:

- `fixtureBacked`
- `productionData`
- `source`
- `warning`

The section also displays a top-level warning that the analytics context is fixture-backed reference data only and not production customer data.

## Error Handling

The Analytics page handles:

- No-linkage empty state.
- Loading state for each linked context card.
- `404` missing fixture IDs.
- `503` V3 domain context unavailable.
- Generic request failures.

Errors are displayed inside the relevant read-only card.

## Mock API Support

Mock API mode includes representative `v3DomainContextLinkage` so no-Docker frontend testing can demonstrate the analytics enrichment path.

This mock data is local development data only. It does not validate backend aggregation, production data quality, customer integrations, or real Miami-Dade operational feeds.

## Boundaries

- Read-only only.
- No analytics backend behavior changes.
- No production data claims.
- No decision, risk, RUL, telemetry, agent, guardrail, or event schema changes.
- No inferred linkage when explicit fields are absent.

## Tests

Frontend tests cover:

- Analytics V3 enrichment when mock linkage exists.
- No-linkage state when no explicit linkage exists.
- Fixture warning and metadata display.
- Missing fixture `404` state.
- Unavailable V3 context state.
- Existing analytics KPI and ontology enrichment rendering.
