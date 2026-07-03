# V3 Digital Twin Fixtures

These fixtures support V3 Phase 5B Digital Twin planning and future validation/loader work.

They are fictional Miami-Dade reference data only:

- `fixtureBacked: true`
- `productionData: false`
- no real customer, facility, carrier, shipment, or operational integration claims
- not loaded by runtime services
- not used for dispatch automation

## Files

- `twin-shipments.yml`: shipment twin snapshots for current-state, replay, and future-state examples.
- `twin-containers.yml`: container twin snapshots with thermal, humidity, battery, and telemetry state.
- `twin-facilities.yml`: facility and warehouse-operational context for twin scenarios.
- `twin-lanes.yml`: lane twin snapshots for normal, delayed, critical recovery, and hurricane disruption scenarios.
- `twin-route-segments.yml`: route segment-level timing and disruption assumptions.
- `twin-events.yml`: timeline events linking telemetry, risk, alerts, decisions, advisory recommendations, approvals, replay, and recovery.
- `twin-predicted-states.yml`: synthetic/reference predicted states attached to twin snapshots.
- `twin-advisory-recommendations.yml`: advisory-only recommendations used in twin comparison.
- `twin-replay-snapshots.yml`: replay-derived twin snapshots and comparison metadata.

## Validation Rules

Future validation should enforce:

- all `twinId` values are unique across fixture files,
- all `shipmentId`, `containerId`, `laneId`, `facilityId`, `carrierId`, `customerId`, `commodityId`, `slaPolicyId`, `incidentId`, and `replayRunId` references resolve to existing V3 fixture data,
- every twin snapshot includes `metadata.fixtureBacked=true` and `metadata.productionData=false`,
- every future-state simulation includes `simulation=true`,
- replay twins include `replayRunId`,
- current-state twins do not claim simulation output,
- advisory recommendations include `advisoryOnly=true` and `executable=false`,
- predicted states include `productionData=false` and a synthetic/reference warning,
- timeline events have monotonic `sequence` values within an incident or twin,
- missing references are reported as unresolved references instead of inferred.

## Future Use

Phase 5C may add an internal read-only loader that validates these fixtures and assembles twin context objects. Phase 5D may expose read-only APIs. Until then, these files are reference data only.
