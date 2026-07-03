# V3 Phase 5A Digital Twin Plan

Phase 5A is planning-only. It defines a future Digital Twin architecture for cold-chain operations without adding services, APIs, runtime behavior, frontend changes, storage, Docker changes, or production claims.

## What The Digital Twin Represents

The Digital Twin represents a structured operational model of a cold-chain shipment and the network around it. It should help operators ask: what is happening now, what happened during a replayed incident, and what may happen under a future scenario.

The twin is not a replacement for live telemetry, risk evaluation, agent decisions, or human approval. It is a read-first context and simulation layer that can combine existing platform evidence:

- shipment and customer context,
- container and device telemetry,
- commodity sensitivity,
- SLA exposure,
- lane/facility/warehouse metadata,
- risk transitions,
- alerts,
- decisions and advisory recommendations,
- approvals and audit records,
- prediction outputs,
- replay runs and simulator scenarios.

## Twin Model

### Shipment Twin

Business meaning: the shipment is the business unit of risk and SLA accountability.

Core fields:

- `shipmentId`
- `customerId`
- `containerIds`
- `commodityIds`
- `slaPolicyId`
- `laneId`
- `carrierId`
- `originFacilityId`
- `destinationFacilityId`
- `plannedDeparture`
- `plannedArrival`
- `currentStatus`
- `slaExposure`
- `currentRiskState`
- `activeIncidentIds`

Operational questions:

- Which shipment is at risk?
- Which customer and SLA are affected?
- Is the shipment still recoverable within SLA?

### Container Twin

Business meaning: the container is the physical cold-chain unit that carries telemetry and risk.

Core fields:

- `containerId`
- `deviceIds`
- `shipmentId`
- `currentLocation`
- `temperatureState`
- `humidityState`
- `doorState`
- `batteryState`
- `telemetryContinuity`
- `riskState`
- `lastSeenAt`

Operational questions:

- What is the current thermal state?
- Is telemetry missing or duplicated?
- Is this container recovering or worsening?

### Facility Twin

Business meaning: the facility is a handoff, storage, or intervention location.

Core fields:

- `facilityId`
- `facilityType`
- `warehouseId`
- `location`
- `coldStorageCapability`
- `operatingStatus`
- `congestionStatus`
- `activeShipmentIds`
- `activeIncidentIds`

Operational questions:

- Which facility is involved?
- Is a facility intervention feasible?
- Could congestion affect SLA recovery?

### Lane Twin

Business meaning: the lane models the planned route and disruption exposure.

Core fields:

- `laneId`
- `originFacilityId`
- `destinationFacilityId`
- `carrierId`
- `plannedTransitTime`
- `region`
- `knownDisruptions`
- `weatherExposure`
- `activeShipmentIds`
- `historicalIncidentIds`

Operational questions:

- Which lane is involved?
- Has this lane had similar incidents?
- Would rerouting or facility intervention reduce risk?

### Incident Timeline Twin

Business meaning: the incident timeline links events, decisions, approvals, recommendations, and replay evidence into a reviewable sequence.

Core fields:

- `incidentId`
- `shipmentId`
- `containerId`
- `openedAt`
- `closedAt`
- `severity`
- `timelineEvents`
- `riskTransitions`
- `alerts`
- `decisions`
- `advisoryRecommendations`
- `approvals`
- `auditEvents`
- `replayRunIds`

Operational questions:

- What happened and in what order?
- What did the system decide?
- What did the advisory layer recommend?
- Was human approval required?
- Can this incident be replayed?

## Relationship To Existing V3 Capabilities

### Domain Context

The Digital Twin should consume the Phase 2 domain graph as its business context backbone. It should not invent customer, shipment, SLA, lane, facility, warehouse, carrier, or commodity relationships.

### Prediction

Prediction outputs from Phase 3 should be attached as advisory risk signals:

- score,
- confidence,
- time horizon,
- explanation,
- evidence fields,
- synthetic/non-production metadata where applicable.

Predictions must not become autonomous twin actions.

### Decision Intelligence

Phase 4 advisory recommendations can be attached to a twin state as non-executing recommendations. The twin may compare:

- actual decision,
- advisory recommendation,
- replay recommendation,
- future-state recommendation.

No comparison should overwrite actual decisions.

### Replay

Replay provides historical reconstruction and deterministic evidence for incident review. Replay Twin mode should reuse replay fixtures and dry-run outputs without mutating history.

### Analytics

Analytics can aggregate twin states into operational views:

- active incidents by lane,
- shipments at SLA risk,
- facility impact,
- recommendation categories,
- recovery outcomes,
- replay comparison results.

Analytics must label simulated or fixture-backed data clearly.

## Twin Types

### Current-State Twin

Represents the latest known operational state from available read models and APIs.

Inputs:

- current telemetry snapshots,
- current risk state,
- open alerts,
- decision ledger,
- domain context,
- prediction health/inference outputs where explicitly enabled,
- advisory recommendation metadata.

Boundary:

- read-only,
- no action execution,
- no inferred production linkage.

### Replay Twin

Represents a historical or fixture-backed scenario using replay input and replay output.

Inputs:

- replay scenario,
- replay run metadata,
- incident linkage,
- historical decision metadata,
- advisory comparison metadata,
- expected risk/decision outcomes.

Boundary:

- dry-run first,
- no mutation of historical records,
- no correction of prior decisions.

### Future-State Simulation

Represents a what-if projection based on assumptions.

Inputs:

- current or replay twin baseline,
- intervention assumptions,
- facility/lane assumptions,
- weather/disruption assumptions,
- prediction outputs,
- advisory recommendation options.

Boundary:

- scenario planning only,
- not production dispatch automation,
- requires operator review before any future action path.

## Data Contracts

### Twin Metadata

Required:

- `twinId`
- `twinType`: `CURRENT_STATE`, `REPLAY`, or `FUTURE_STATE`
- `source`
- `createdAt`
- `productionData`
- `fixtureBacked`
- `simulation`
- `warning`

Optional:

- `scenarioId`
- `replayRunId`
- `incidentId`
- `operator`
- `dataFreshness`
- `limitations`

### Twin Entity Snapshot

Required:

- `entityType`
- `entityId`
- `stateTimestamp`
- `summary`
- `relationships`

Optional:

- `measurements`
- `riskState`
- `predictions`
- `decisions`
- `recommendations`
- `alerts`
- `auditRefs`
- `unresolvedReferences`

### Twin Timeline Event

Required:

- `sequence`
- `timestamp`
- `eventType`
- `entityType`
- `entityId`
- `summary`
- `source`

Optional:

- `payloadRef`
- `riskBefore`
- `riskAfter`
- `decisionId`
- `recommendationId`
- `approvalId`
- `auditEventId`
- `replayRunId`
- `explanation`

### Twin Comparison

Required:

- `baselineTwinId`
- `comparisonTwinId`
- `comparisonType`
- `differences`
- `confidence`
- `limitations`
- `advisoryOnly`

Optional:

- `riskDelta`
- `slaDelta`
- `temperatureDelta`
- `decisionDelta`
- `recommendationDelta`
- `businessImpactSummary`

## API Proposal

Initial APIs should be read-only and clearly scoped under V3:

- `GET /v3/digital-twin/shipments/{shipmentId}`
- `GET /v3/digital-twin/containers/{containerId}`
- `GET /v3/digital-twin/incidents/{incidentId}/timeline`
- `GET /v3/digital-twin/replay-runs/{replayRunId}`
- `POST /v3/digital-twin/scenarios/compare`

BFF proxy candidates:

- `GET /api/bff/v3/digital-twin/shipments/{shipmentId}`
- `GET /api/bff/v3/digital-twin/containers/{containerId}`
- `GET /api/bff/v3/digital-twin/incidents/{incidentId}/timeline`
- `GET /api/bff/v3/digital-twin/replay-runs/{replayRunId}`
- `POST /api/bff/v3/digital-twin/scenarios/compare`

Response requirements:

- always include metadata,
- state whether data is production, fixture-backed, simulated, or replay-derived,
- include unresolved references instead of inventing missing relationships,
- return clean `404` for missing IDs,
- return clean unavailable responses for missing upstream services,
- never expose stack traces.

Mutation endpoints are out of scope for early Digital Twin phases.

## UI Proposal

The first UI should be a read-only `V3 Twin` page or panel with:

- ID inputs for shipment, container, incident, and replay run,
- current-state summary cards,
- incident timeline,
- risk/temperature/humidity state summary,
- decision versus advisory recommendation comparison,
- prediction signal cards where available,
- replay comparison section,
- scenario metadata warnings,
- explicit labels:
  - `Current state`
  - `Replay`
  - `Future simulation`
  - `Fixture-backed`
  - `Not production dispatch automation`

No UI action should execute operational changes.

## Risk Boundaries

- Do not present simulation as observed operational truth.
- Do not claim real customer, carrier, facility, or Miami-Dade integrations unless verified.
- Do not infer domain relationships from weak identifiers.
- Do not use predictions as action commands.
- Do not bypass HITL, guardrails, kill switch, or audit boundaries.
- Do not overwrite actual decisions with replay or simulated recommendations.
- Do not create a production digital twin service before the read-only contracts are validated.

## No Production Claims

Phase 5A does not prove:

- production digital twin operation,
- real-time network simulation,
- real customer data integration,
- carrier/facility system integration,
- automated dispatch,
- production-grade prediction quality.

It only defines a target architecture and sequencing plan.

## Phase 5B+ Implementation Sequence

### Phase 5B: Twin Data Contract And Fixtures

- Define JSON/YAML fixture format for shipment, container, facility, lane, and incident twin snapshots.
- Add fictional Miami-Dade reference twin fixtures.
- Validate fixture references.

### Phase 5C: Read-Only Twin Assembler

- Assemble current-state and replay-state twin objects from existing fixture/domain/replay data.
- Keep it internal and test-only at first.
- Reject invalid or unresolved references safely.

### Phase 5D: Twin Query APIs

- Expose read-only Digital Twin APIs.
- Include metadata and warnings.
- Add BFF proxy endpoints.

### Phase 5E: Twin Console UI

- Add a read-only `V3 Twin` page.
- Show current-state, replay, timeline, and comparison views.
- Preserve non-production and simulation labels.

### Phase 5F: Replay-To-Twin Integration

- Convert replay scenario metadata and dry-run outputs into Replay Twin views.
- Compare historical decision versus advisory recommendation.
- Keep replay non-mutating.

### Phase 5G: Future-State Simulation Prototype

- Add deterministic what-if assumptions.
- Compare baseline and simulated outcomes.
- Keep outputs advisory and non-executing.

### Phase 5H: Twin Analytics

- Aggregate twin scenarios into lane, facility, incident, and recovery metrics.
- Label simulated results separately from observed results.

### Phase 5I: Closeout And Validation

- Document boundaries, evidence, gaps, and readiness for Phase 6.
- Validate no runtime action execution was introduced.
