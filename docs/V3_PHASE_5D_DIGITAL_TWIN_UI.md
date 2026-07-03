# V3 Phase 5D: Digital Twin Console UI

Status: implemented as a read-only console surface.

## Purpose

Phase 5D adds a React console page for inspecting fixture-backed Digital Twin context through the existing console-bff V3 Digital Twin proxy APIs.

This is a visualization slice only. It does not add mutation actions, execute recommendations, change risk or decision behavior, introduce persistence, or claim production Digital Twin capability.

## UI Scope

The console now includes a `V3 Digital Twin` navigation item. The page supports lookup inputs for:

- `shipmentId`
- `laneId`
- `replaySnapshotId`

The page calls:

- `GET /api/bff/v3/digital-twin/shipments/{shipmentId}`
- `GET /api/bff/v3/digital-twin/shipments/{shipmentId}/timeline`
- `GET /api/bff/v3/digital-twin/lanes/{laneId}`
- `GET /api/bff/v3/digital-twin/replay-snapshots/{replaySnapshotId}`

## Displayed Context

The page renders structured cards for:

- shipment twin summary
- container state
- facility and lane context
- predicted state
- advisory recommendation overlay
- timeline events
- replay snapshot context

It also includes a visual timeline that distinguishes:

- actual events
- predicted or simulated events
- advisory recommendation markers
- replay snapshot markers

## Fixture Metadata

Every loaded result displays the metadata returned by the V3 Digital Twin APIs:

- `fixtureBacked=true`
- `productionData=false`
- `source=docs/fixtures/v3/digital-twin`
- warning text explaining that the result is fixture-backed reference data only

The page also includes a top-level warning that the Digital Twin view is fictional, read-only, and non-production.

## Error Handling

The page handles:

- loading state
- empty state
- clean 404 for missing fixture IDs
- clean unavailable state when the BFF or ontology-service cannot provide Digital Twin context
- generic request failures

## Mock API Support

`VITE_API_MODE=mock` returns representative Digital Twin data for no-Docker local testing. Mock data preserves the same fixture-backed and non-production metadata as the real BFF response shape.

## Boundaries

Phase 5D does not:

- add mutation endpoints,
- change backend runtime behavior,
- change decision, risk, RUL, telemetry, agent, or guardrail logic,
- introduce Neo4j or another graph database,
- add Docker or infrastructure requirements,
- call LLMs,
- claim real customer, carrier, facility, or Miami-Dade integrations.

## Validation

Validated with:

```bash
cd web/console && npm run test:run
cd web/console && npm run build
./scripts/test-fast.sh
```

The local environment used the NVM Node binary because the Homebrew Node installation on this machine currently fails to load its ICU library.
