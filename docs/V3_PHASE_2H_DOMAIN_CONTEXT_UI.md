# V3 Phase 2H Domain Context UI

Status: implemented as a read-only frontend slice. This is fixture-backed reference data only and does not change runtime decision behavior.

## Purpose

Phase 2H exposes the V3 domain-context foundation in the React console so operators and reviewers can see how shipment, customer, incident, and replay context could support future decision intelligence, analytics, and Copilot grounding.

This page is not a production customer-data workflow. It reads the V3 BFF proxy endpoints added in Phase 2G and preserves the metadata warning returned by ontology-service.

## UI Surface

The console navigation includes a `V3 Context` page.

The page provides four independent read-only lookups:

- Shipment context: `GET /api/bff/v3/domain/shipments/{shipmentId}/context`
- Customer impact: `GET /api/bff/v3/domain/customers/{customerId}/impact`
- Incident timeline: `GET /api/bff/v3/domain/incidents/{incidentId}/timeline`
- Replay-linked incident context: `GET /api/bff/v3/domain/replay-runs/{replayRunId}/incident-context`

Each lookup renders structured cards and a raw JSON detail view for review.

## Required Metadata Display

Every successful result displays:

- `fixtureBacked`
- `productionData`
- `source`
- `warning`

The page also shows a top-level warning:

> Fixture-backed reference data only.

This makes the boundary visible before an operator loads any context.

## Error Handling

The page handles:

- Loading state per lookup.
- Empty state before context is loaded.
- `404` missing fixture IDs.
- `503` ontology/domain-context unavailability.
- Generic request failures.

The UI does not expose stack traces and does not infer missing business relationships.

## What This Proves

This slice proves the console can consume the V3 domain-context contract through the BFF and present business-domain context without modifying existing operational behavior.

It demonstrates how future phases can enrich:

- Decision Center rationale.
- Analytics by customer, SLA, lane, facility, and incident.
- Copilot grounding with structured operational context.
- Replay-linked incident investigation.

## Boundaries

- Read-only only.
- No mutation actions.
- No production customer data.
- No real Miami-Dade customer, carrier, or facility integrations.
- No changes to risk, RUL, telemetry, agent, guardrail, or event schemas.
- No backend behavior changes in this phase.

## Tests

Frontend tests cover:

- Page rendering.
- Shipment context success.
- Customer impact success.
- Incident timeline success.
- Replay-linked context success.
- Fixture warning visibility.
- Missing-resource `404` state.
- Unavailable-service state.

Run:

```bash
cd web/console
npm run test:run
npm run build
```
