# V3 Phase 5C Digital Twin Validation, Loader, APIs, And BFF Proxy

Phase 5C makes the Phase 5B Digital Twin fixture data machine-validated and queryable through read-only ontology-service and console-bff endpoints.

This is still fictional/reference data only. It does not change decision, risk, RUL, telemetry, agent, replay, analytics, Docker, persistence, or frontend behavior.

## What Was Added

- Digital Twin fixtures are copied into ontology-service classpath resources under `v3-digital-twin-fixtures/`.
- `ontology-service` validates the fixture set before assembling an in-memory graph.
- `ontology-service` exposes read-only query endpoints.
- `console-bff` exposes read-only proxy endpoints.
- Every response preserves fixture metadata:
  - `fixtureBacked=true`
  - `source=docs/fixtures/v3/digital-twin`
  - `productionData=false`
  - warning that the data is fixture-backed reference data only

## Validation Scope

The validator checks:

- required fields,
- duplicate IDs,
- missing references,
- shipment/container/facility/lane/route/event/prediction/replay consistency,
- valid timestamps,
- timeline ordering within incidents,
- route segment sequence uniqueness,
- `fixtureBacked=true`,
- `productionData=false`,
- advisory recommendations are non-executable,
- replay snapshots do not mutate history and do not change payload schemas.

The Digital Twin validator also validates references against the V3 domain fixtures for shipments, customers, commodities, SLA policies, facilities, warehouses, carriers, lanes, incidents, and replay runs.

## Ontology-Service APIs

- `GET /v3/digital-twin/shipments/{shipmentId}`
- `GET /v3/digital-twin/shipments/{shipmentId}/timeline`
- `GET /v3/digital-twin/lanes/{laneId}`
- `GET /v3/digital-twin/replay-snapshots/{replaySnapshotId}`

Missing IDs return clean `404` responses with the same fixture metadata. Fixture load failures return a clean `503` response without stack traces.

## Console-BFF APIs

- `GET /api/bff/v3/digital-twin/shipments/{shipmentId}`
- `GET /api/bff/v3/digital-twin/shipments/{shipmentId}/timeline`
- `GET /api/bff/v3/digital-twin/lanes/{laneId}`
- `GET /api/bff/v3/digital-twin/replay-snapshots/{replaySnapshotId}`

The BFF does not interpret or enrich the Digital Twin response. It proxies the ontology-service response and preserves the fixture metadata. If ontology-service is unavailable, the BFF returns a clean `503`.

## Safety Boundaries

- Read-only only.
- No mutation endpoints.
- No frontend UI yet.
- No production customer, carrier, facility, or Miami-Dade integration claim.
- No graph database, Neo4j, or persistence.
- No decision/risk/RUL/agent behavior change.
- No LLM calls.

## Tests

Covered by:

- ontology-service fixture validation tests,
- ontology-service graph loader tests,
- ontology-service controller tests,
- console-bff proxy tests.

Validation commands:

```bash
mvn -pl ontology-service -am test
mvn -pl console-bff -am test
./scripts/test-fast.sh
```

## Future Work

Phase 5D may add a read-only console Digital Twin page. Future phases may connect replay output and deterministic future-state simulation to these query APIs, but those changes must remain visibly non-production until real governed data exists.
