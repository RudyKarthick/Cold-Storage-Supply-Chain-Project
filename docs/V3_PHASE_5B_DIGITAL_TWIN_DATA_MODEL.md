# V3 Phase 5B Digital Twin Data Model And Fixtures

Phase 5B creates the data model and fictional fixture foundation for future Digital Twin validation, loading, APIs, and UI. It does not load fixtures into runtime services and does not change decision, risk, RUL, telemetry, agent, replay, analytics, Docker, or frontend behavior.

## Fixture Location

Fixtures live under:

```text
docs/fixtures/v3/digital-twin/
```

This location is intentional. Phase 5B data is still reference material for design and validation, not service runtime configuration. Moving selected fixtures into service resources should wait until Phase 5C or later, after validation rules and loader boundaries are implemented.

## Fixture Files

- `README.md`
- `twin-shipments.yml`
- `twin-containers.yml`
- `twin-facilities.yml`
- `twin-lanes.yml`
- `twin-route-segments.yml`
- `twin-events.yml`
- `twin-predicted-states.yml`
- `twin-advisory-recommendations.yml`
- `twin-replay-snapshots.yml`

## Covered Scenarios

The fixtures include:

- current-state twin example: `twin-current-shp-pharma-001`
- replay twin example: `twin-replay-shp-pharma-001`
- future-state simulation example: `twin-future-shp-pharma-001`
- normal route: `twin-lane-portmiami-medley-normal`
- delayed route: `twin-lane-doral-homestead-delayed`
- critical shipment recovery scenario: `future-pharma-facility-intervention`
- hurricane disruption scenario: `replay-hurricane-pharma`

All scenarios are fictional Miami-Dade reference examples.

## Data Model

### Twin Shipment

Represents shipment-level operational state and business context.

Required fields:

- `twinId`
- `twinType`
- `scenarioId`
- `shipmentId`
- `customerId`
- `containerIds`
- `commodityIds`
- `slaPolicyId`
- `laneId`
- `carrierId`
- `currentStatus`
- `slaExposure`
- `currentRiskState`
- `unresolvedReferences`

Relationship requirements:

- `shipmentId` should reference a V3 shipment fixture.
- `customerId` should reference a V3 customer fixture.
- `containerIds` should appear in container twins or shipment fixtures.
- `commodityIds` should reference V3 commodity fixtures.
- `slaPolicyId` should reference a V3 SLA policy fixture.
- `laneId` should reference a V3 lane fixture.
- `carrierId` should reference a V3 carrier fixture.

### Twin Container

Represents container telemetry, location, and risk state.

Required fields:

- `twinId`
- `twinType`
- `containerId`
- `shipmentId`
- `deviceIds`
- `stateTimestamp`
- `currentLocation`
- `temperatureState`
- `humidityState`
- `batteryState`
- `telemetryContinuity`
- `riskState`
- `lastSeenAt`

Relationship requirements:

- `shipmentId` should resolve to a twin shipment or V3 shipment.
- `deviceIds` should match shipment/device fixture references where available.
- `riskState` should align with the related shipment twin state unless explicitly documented as a future-state delta.

### Twin Facility

Represents handoff and intervention locations.

Required fields:

- `twinId`
- `facilityId`
- `warehouseId`
- `facilityType`
- `location`
- `coldStorageCapability`
- `operatingStatus`
- `congestionStatus`

Relationship requirements:

- `facilityId` should reference a V3 facility fixture.
- `warehouseId` should reference a V3 warehouse fixture.
- `activeShipmentIds` should reference V3 shipment fixtures.
- `activeIncidentIds` should reference V3 incident fixtures.

### Twin Lane And Route Segment

Represents route/lane context and segment-level assumptions.

Required lane fields:

- `twinId`
- `laneId`
- `originFacilityId`
- `destinationFacilityId`
- `carrierId`
- `plannedTransitTimeMinutes`
- `region`
- `routeScenario`
- `disruptionStatus`

Required segment fields:

- `segmentId`
- `laneId`
- `sequence`
- `plannedDurationMinutes`
- `disruption`
- `riskContribution`

Relationship requirements:

- route segment `laneId` should resolve to a lane fixture.
- segment sequence should be unique and ordered within a lane.
- origin/destination facility references should resolve where present.

### Twin Timeline Event

Represents event ordering for incident and replay review.

Required fields:

- `eventId`
- `twinId`
- `sequence`
- `timestamp`
- `eventType`
- `entityType`
- `entityId`
- `summary`
- `source`

Relationship requirements:

- `twinId` should resolve to a twin shipment or related twin snapshot.
- `incidentId`, when present, should reference a V3 incident fixture.
- sequence values should be monotonic within the same `twinId` or incident.

### Twin Predicted State

Represents synthetic/reference prediction signals attached to a twin.

Required fields:

- `predictionId`
- `twinId`
- `shipmentId`
- `containerId`
- `predictionType`
- `predictionScore`
- `confidence`
- `timeHorizonHours`
- `productionData`
- `trainingData`
- `explanationSummary`

Boundary:

- `productionData` must be `false`.
- `trainingData` must remain `synthetic` until real governed datasets exist.
- predictions are advisory signals, not actions.

### Twin Advisory Recommendation

Represents non-executing advisory options attached to a twin.

Required fields:

- `recommendationId`
- `twinId`
- `shipmentId`
- `containerId`
- `actionType`
- `rank`
- `score`
- `confidence`
- `advisoryOnly`
- `executable`
- `requiresHumanApproval`
- `guardrailStatus`
- `policyFactors`
- `explanation`

Boundary:

- `advisoryOnly` must be `true`.
- `executable` must be `false`.
- recommendations must not imply execution or mutation.

### Twin Replay Snapshot

Represents dry-run replay comparison context.

Required fields:

- `replaySnapshotId`
- `twinId`
- `replayRunId`
- `incidentId`
- `shipmentId`
- `containerId`
- `replayType`
- `replayStatus`
- `historicalDecision`
- `currentAdvisoryRecommendation`
- `historyMutated`
- `advisoryOnly`
- `payloadSchemaChanged`

Boundary:

- `historyMutated` must be `false`.
- `payloadSchemaChanged` must be `false`.
- replay comparison must not alter telemetry events or decision history.

## Global Metadata Requirements

Every fixture file must include:

- `fixtureBacked: true`
- `productionData: false`
- `source: docs/fixtures/v3/digital-twin`
- warning text that the data is fictional/reference-only

## Validation Rules

Future Phase 5 validation should check:

- unique IDs across fixture files,
- required field presence,
- valid twin types: `CURRENT_STATE`, `REPLAY`, `FUTURE_STATE`,
- valid references to Phase 2 domain fixtures,
- valid references between twin files,
- replay twins include `replayRunId`,
- future-state twins include simulation assumptions,
- advisory recommendations are non-executable,
- predicted states are synthetic/non-production,
- timeline sequence ordering,
- route segment sequence ordering,
- unresolved references are explicit and not hidden.

## Limitations

- Fixtures are not loaded by runtime services.
- No Digital Twin API exists yet.
- No Digital Twin UI exists yet.
- No production customer, carrier, facility, or Miami-Dade integration is claimed.
- Future-state outcomes are deterministic planning examples, not operational forecasts.

## Prepared For Future Phases

Phase 5B prepares:

- Phase 5C read-only twin assembler,
- Phase 5D twin query APIs,
- Phase 5E console twin UI,
- Phase 5F replay-to-twin integration,
- Phase 5G future-state simulation prototype,
- Phase 5H twin analytics.
