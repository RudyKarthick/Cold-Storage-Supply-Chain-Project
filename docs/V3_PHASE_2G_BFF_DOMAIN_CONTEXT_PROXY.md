# V3 Phase 2G BFF Domain Context Proxy

Status: read-only BFF proxy foundation. This phase does not modify the frontend, does not add mutation routes, and does not change decision, risk, RUL, telemetry, agent, or ontology behavior.

## Purpose

Phase 2G exposes the ontology-service V3 fixture-backed domain context APIs through console-bff so future console pages can consume domain context through the normal browser-facing BFF boundary.

The BFF does not create, infer, rewrite, or enrich V3 domain context in this phase. It proxies ontology-service responses and preserves fixture metadata and warnings.

## BFF Endpoints

The following read-only endpoints were added:

- `GET /api/bff/v3/domain/shipments/{shipmentId}/context`
- `GET /api/bff/v3/domain/customers/{customerId}/impact`
- `GET /api/bff/v3/domain/incidents/{incidentId}/timeline`
- `GET /api/bff/v3/domain/replay-runs/{replayRunId}/incident-context`

No POST, PUT, PATCH, or DELETE endpoints were added.

## Metadata Preservation

Successful ontology responses are proxied with fixture metadata intact:

```json
{
  "fixtureBacked": true,
  "source": "docs/fixtures/v3",
  "productionData": false,
  "warning": "V3 domain context is fixture-backed reference data only."
}
```

The BFF unavailable response also includes the same boundary metadata.

## Error Behavior

- Missing ontology records propagate as clean `404` responses when ontology-service returns `404`.
- Ontology-service unavailability returns `503` with `error=ontology_unavailable`.
- Internal stack traces are not exposed to the console.

## Implementation Boundary

Added:

- BFF `V3DomainController`
- V3 methods on `OntologyClient`
- V3 methods on `WebClientOntologyClient`
- `OntologyServiceException` for preserving upstream status/body responses
- controller tests for success, metadata preservation, 404, unavailable handling, and mutation rejection

Not added:

- frontend integration
- decision-to-domain linkage
- graph mutation APIs
- production data loading
- Neo4j or persistence

## Future Phase 2H/2I Path

Future phases can use these BFF endpoints to enrich the console Decision Center, Analytics, Copilot, or Incident views. Until real operational linkage exists, UI text must continue to show that the data is fixture-backed reference data only.
