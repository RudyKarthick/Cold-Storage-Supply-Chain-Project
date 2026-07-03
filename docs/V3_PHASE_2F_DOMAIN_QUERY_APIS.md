# V3 Phase 2F Domain Query APIs

Status: read-only fixture-backed API foundation. These endpoints expose fictional V3 domain context for reference/demo use only and do not change operational decision behavior.

## Purpose

Phase 2F exposes the validated V3 domain graph through safe read-only ontology-service endpoints. The endpoints are backed by the fictional V3 fixture data and the in-memory graph foundation from Phase 2E.

This is not a production graph database, not a production customer integration, and not a decision engine.

## Endpoints

The following GET endpoints are available:

- `GET /v3/domain/shipments/{shipmentId}/context`
- `GET /v3/domain/customers/{customerId}/impact`
- `GET /v3/domain/incidents/{incidentId}/timeline`
- `GET /v3/domain/replay-runs/{replayRunId}/incident-context`

No mutation endpoints are added.

## Response Metadata

Every success and error response includes metadata:

```json
{
  "fixtureBacked": true,
  "source": "docs/fixtures/v3",
  "productionData": false,
  "warning": "V3 domain context is fixture-backed reference data only."
}
```

This metadata is mandatory. It prevents fictional reference data from being mistaken for real Miami-Dade customer, carrier, facility, or enterprise integration data.

## Error Behavior

Missing root IDs return `404` with a clean error response, for example:

```json
{
  "error": "shipment_not_found",
  "message": "No V3 fixture shipment found for id shp-missing",
  "metadata": {
    "fixtureBacked": true,
    "source": "docs/fixtures/v3",
    "productionData": false,
    "warning": "V3 domain context is fixture-backed reference data only."
  }
}
```

If fixture graph loading fails, endpoints return `503` with `domain_graph_unavailable`. Internal stack traces are logged server-side and are not exposed in the API response.

## Runtime Boundary

The endpoint layer:

- is read-only;
- uses the Phase 2D validator before graph assembly;
- uses the Phase 2E in-memory graph;
- does not persist fixture data;
- does not introduce Neo4j or another graph database;
- does not modify existing V2 ontology or business-rule endpoints;
- does not affect RUL, risk, telemetry, agent, alert, guardrail, BFF, or frontend behavior.

## Fixture Loading

The fictional V3 fixtures are packaged under ontology-service classpath resources for these read-only endpoints. The response metadata still identifies the conceptual fixture source as `docs/fixtures/v3` because that remains the planning/reference source of truth.

If future phases move from fixtures to real operational data, this metadata and warning must change only after implementation and verification prove the new source.

## Tests

Phase 2F tests cover:

- successful shipment context response;
- successful customer impact response;
- successful incident timeline response;
- successful replay-linked incident context response;
- fixture metadata on responses;
- missing shipment returns `404`;
- POST/mutation route is not allowed.

## Future Phase 2G Preparation

Phase 2G can now add BFF or UI enrichment against these read-only endpoints, but it must preserve the fixture-backed warning until real operational linkage exists.

Future production-readiness work still needs:

- authentication/authorization review for domain context;
- real source-system ownership;
- effective-dated relationship handling;
- pagination/filtering where necessary;
- contract tests between BFF and ontology-service;
- explicit separation of demo fixtures from production data.
