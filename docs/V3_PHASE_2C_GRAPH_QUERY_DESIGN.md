# V3 Phase 2C Graph Query Design

Status: design-only. No graph query runtime, endpoint, service, schema, Docker configuration, or production graph database is implemented by this document.

## Purpose

Phase 2C defines how the fictional V3 domain fixtures can eventually become queryable as a read-only operational context graph. The design supports future Decision Context, analytics enrichment, and Copilot grounding without changing RUL, risk, telemetry, agent, guardrail, alert, or audit behavior.

The recommended implementation path is deliberately conservative: start with validated in-memory YAML loading inside ontology-service or a clearly separate read-only graph module, then expose read-only query APIs only after validation and ownership boundaries are clear.

## Recommended Implementation Approach

### Extend ontology-service first

The first implementation should extend ontology-service rather than introduce a new graph database or service. Ontology-service already owns business metadata concepts such as customers, facilities, lanes, warehouses, SLA policies, commodities, carriers, containers, and thermal profiles. V3 Phase 2C can reuse that boundary for read-only domain context if the loader remains isolated and explicitly disabled or fixture-scoped.

Recommended first implementation:

1. Keep V3 fixtures under `docs/fixtures/v3/` until a loader is implemented.
2. Copy selected fixtures into `ontology-service/src/main/resources/v3/fixtures/` only when a read-only loader and tests are added.
3. Load YAML into in-memory immutable maps on startup under a non-production profile or explicit feature flag.
4. Validate required fields and references before exposing any read-only endpoint.
5. Return explicit `missingContext` and `unsupportedLinkages` values instead of inferred relationships.

### Use in-memory YAML loading first

In-memory YAML loading is the safest first step because:

- the fixture set is small;
- the data is fictional and reference-only;
- no production persistence or migration is required;
- validation can be unit-tested quickly;
- the graph can be represented as typed maps plus explicit edge lists;
- read-only query behavior can be proven before choosing a storage engine.

This approach also keeps Phase 2C compatible with local no-Docker development.

### When a real graph database is justified

A production graph database such as Neo4j, Amazon Neptune, JanusGraph, or a relational graph/read-model approach would be justified only after the project has evidence that:

- query depth exceeds simple typed joins;
- operators need multi-hop traversal across many incidents, shipments, lanes, facilities, carriers, and customers;
- relationship history and effective-dating become core requirements;
- graph queries become too slow or too complex for ontology-service;
- multiple services need a stable graph query boundary;
- production-like data volume requires indexed graph traversal;
- governance for real customer and enterprise integration data exists.

### Why not Neo4j yet

Do not introduce Neo4j or another graph database in Phase 2C because:

- the current data is fictional fixtures, not production operational data;
- relationship count is small and can be validated in memory;
- adding a graph database would increase Docker, persistence, security, backup, and deployment complexity before product value is proven;
- V3 still needs read-only API contracts and missing-context behavior before storage optimization;
- graph database adoption would risk making the project look infrastructure-driven instead of operator-question-driven.

## Read-Only Graph Query Capabilities

The first graph query layer should support these capabilities:

### `getShipmentContext(shipmentId)`

Returns shipment-centered context:

- shipment details;
- customer and priority;
- SLA policy;
- commodities and thermal requirements;
- container and device IDs when known;
- lane, carrier, origin, destination, and handoff facilities;
- related incidents and replay runs;
- `missingContext` for unknown or unsupported links.

### `getCustomerImpact(customerId)`

Returns customer-centered operational impact:

- customer priority and default SLA policy;
- active or planned shipments;
- open incidents;
- affected lanes, carriers, commodities, and facilities;
- active critical/warning counts when incident data exists;
- unsupported decision/risk linkage until Phase 2D links decisions to domain context.

### `getDecisionContext(decisionId)`

Returns decision-centered context only when a decision can be linked to domain data:

- decision reference;
- alert/risk/shipment/container linkage when available;
- customer, SLA, lane, facility, carrier, commodity, incident, and replay context;
- approval and audit references when known;
- explicit `missingContext` when fixture data does not contain a decision record.

Phase 2C should not infer a shipment from a container ID unless an explicit shipment-to-container relationship exists.

### `getIncidentTimeline(incidentId)`

Returns an ordered incident timeline assembled from fixture references:

- incident opened/resolved timestamps;
- alert references;
- risk state references;
- decision references;
- recommendation references;
- approval references;
- audit event references;
- replay run references.

Future implementation can enrich this with real service-owned timestamps once read-only integration is approved.

### `getLaneRiskView(laneId)`

Returns lane-centered context:

- lane metadata;
- origin and destination facilities;
- handoff facilities;
- default carrier;
- shipments currently using the lane;
- incidents on the lane;
- risk tags and missing operational data.

### `getReplayLinkedIncidentContext(replayRunId)`

Returns replay-centered context:

- replay run metadata;
- linked incident;
- linked shipment, customer, SLA, lane, facility, carrier, and commodity context;
- replay source and result;
- warning that fixture replay linkage is design/reference data until connected to actual replay execution metadata.

## Proposed Internal Domain Graph Model

### Nodes

Initial node types:

- `Customer`
- `Shipment`
- `Container`
- `Device`
- `Commodity`
- `SlaPolicy`
- `TransportLane`
- `Facility`
- `Warehouse`
- `Carrier`
- `Operator`
- `Alert`
- `RiskState`
- `Decision`
- `Recommendation`
- `Approval`
- `AuditEvent`
- `ReplayRun`
- `Incident`

Each node should include:

- `id`
- `type`
- `displayName`
- `sourceFile`
- `sourceVersion`
- `fictionalData: true` for fixture-backed records
- `lastLoadedAt`
- `attributes`

### Edges

Initial edge types:

- `CUSTOMER_HAS_SLA_POLICY`
- `CUSTOMER_OWNS_SHIPMENT`
- `SHIPMENT_USES_CONTAINER`
- `SHIPMENT_CARRIES_COMMODITY`
- `SHIPMENT_FOLLOWS_LANE`
- `SHIPMENT_HANDLED_BY_CARRIER`
- `SHIPMENT_STARTS_AT_FACILITY`
- `SHIPMENT_ENDS_AT_FACILITY`
- `FACILITY_CONTAINS_WAREHOUSE`
- `LANE_USES_CARRIER`
- `LANE_STARTS_AT_FACILITY`
- `LANE_ENDS_AT_FACILITY`
- `LANE_HAS_HANDOFF_FACILITY`
- `INCIDENT_AFFECTS_CUSTOMER`
- `INCIDENT_AFFECTS_SHIPMENT`
- `INCIDENT_OCCURS_ON_LANE`
- `INCIDENT_INVOLVES_CARRIER`
- `INCIDENT_REFERENCES_ALERT`
- `INCIDENT_REFERENCES_RISK_STATE`
- `INCIDENT_REFERENCES_DECISION`
- `INCIDENT_REFERENCES_RECOMMENDATION`
- `INCIDENT_REFERENCES_APPROVAL`
- `INCIDENT_REFERENCES_AUDIT_EVENT`
- `REPLAY_RUN_REPRODUCES_INCIDENT`

### Relationship validation

The loader should validate:

- every referenced ID exists in the expected node type;
- shipment SLA belongs to the shipment customer unless explicitly overridden;
- lane origin/destination matches shipment origin/destination unless a diversion is recorded;
- every replay run references an existing incident;
- every incident references an existing shipment, customer, lane, carrier, facility, and SLA policy;
- duplicate IDs fail validation;
- unsupported link types are ignored only if explicitly documented.

### Missing-reference handling

Missing references should not be guessed. Query responses should include:

```json
{
  "missingContext": [
    {
      "field": "decisionId",
      "value": "decision-v3-pharma-001",
      "reason": "fixture_reference_not_loaded",
      "impact": "Decision context can show incident reference but cannot show decision payload yet."
    }
  ]
}
```

For fixture validation, hard reference failures should fail loading unless the relationship is explicitly allowed to be unresolved. For query responses, unresolved optional service-owned records should be returned as `missingContext`.

### Versioning

Each graph fixture load should include:

- `fixtureSetVersion`, initially `v3-phase-2b-001`;
- source file names and checksums;
- load timestamp;
- schema version;
- validation result;
- fictional-data marker.

Future effective-dated records should add:

- `validFrom`;
- `validTo`;
- `sourceSystem`;
- `sourceRecordVersion`.

### Fixture source metadata

Every response sourced from Phase 2B fixtures should include:

```json
{
  "source": {
    "kind": "fictional_fixture",
    "fixtureSet": "docs/fixtures/v3",
    "fixtureSetVersion": "v3-phase-2b-001",
    "productionData": false
  }
}
```

This prevents fixture data from being mistaken for real enterprise integration data.

## API Proposal

These paths are proposed only. They are not implemented in Phase 2C.

### `GET /ontology/v3/domain/shipments/{shipmentId}/context`

Response shape:

```json
{
  "shipmentId": "shp-pharma-001",
  "shipment": {},
  "customer": {},
  "slaPolicy": {},
  "commodities": [],
  "containers": [],
  "devices": [],
  "lane": {},
  "carrier": {},
  "originFacility": {},
  "destinationFacility": {},
  "handoffFacilities": [],
  "incidents": [],
  "replayRuns": [],
  "missingContext": [],
  "source": {}
}
```

Nullable fields: `devices`, `incidents`, `replayRuns`, and `handoffFacilities` may be empty arrays. `originFacility` and `destinationFacility` should be nullable only when validation allows partial fixture loading.

### `GET /ontology/v3/domain/customers/{customerId}/impact`

Response shape:

```json
{
  "customerId": "cust-biscayne-pharma",
  "customer": {},
  "defaultSlaPolicy": {},
  "shipments": [],
  "openIncidents": [],
  "affectedLanes": [],
  "affectedFacilities": [],
  "affectedCarriers": [],
  "impactSummary": {
    "shipmentCount": 1,
    "openIncidentCount": 1,
    "criticalIncidentCount": 1
  },
  "missingContext": [],
  "source": {}
}
```

### `GET /ontology/v3/domain/decisions/{decisionId}/context`

Response shape:

```json
{
  "decisionId": "decision-v3-pharma-001",
  "decision": null,
  "incident": {},
  "shipment": {},
  "customer": {},
  "slaPolicy": {},
  "lane": {},
  "facility": {},
  "carrier": {},
  "approval": null,
  "auditEvents": [],
  "missingContext": [],
  "source": {}
}
```

Nullable fields: `decision` may be null for Phase 2B fixtures because decision payloads are referenced but not modeled as full records. The response must state this clearly in `missingContext`.

### `GET /ontology/v3/domain/incidents/{incidentId}/timeline`

Response shape:

```json
{
  "incidentId": "inc-hurricane-pharma-001",
  "incident": {},
  "timeline": [
    {
      "timestamp": "2026-07-15T13:22:00Z",
      "type": "INCIDENT_OPENED",
      "entityId": "inc-hurricane-pharma-001",
      "summary": "Severe weather pharma lane temperature excursion"
    }
  ],
  "relatedContext": {
    "shipmentId": "shp-pharma-001",
    "customerId": "cust-biscayne-pharma",
    "laneId": "lane-mia-air-doral-pharma"
  },
  "missingContext": [],
  "source": {}
}
```

### `GET /ontology/v3/domain/lanes/{laneId}/risk-view`

Response shape:

```json
{
  "laneId": "lane-mia-air-doral-pharma",
  "lane": {},
  "originFacility": {},
  "destinationFacility": {},
  "handoffFacilities": [],
  "defaultCarrier": {},
  "shipments": [],
  "incidents": [],
  "riskTags": [],
  "missingContext": [],
  "source": {}
}
```

### `GET /ontology/v3/domain/replay-runs/{replayRunId}/incident-context`

Response shape:

```json
{
  "replayRunId": "replay-v3-hurricane-pharma-001",
  "replayRun": {},
  "incident": {},
  "shipment": {},
  "customer": {},
  "slaPolicy": {},
  "lane": {},
  "facility": {},
  "carrier": {},
  "fixtureOnly": true,
  "missingContext": [],
  "source": {}
}
```

### Error handling

Recommended status behavior:

- `200 OK`: record found, with possible `missingContext`.
- `400 Bad Request`: malformed ID or unsupported query parameter.
- `404 Not Found`: requested root entity is not present in the loaded graph.
- `409 Conflict`: validation found conflicting relationships and the graph is unavailable.
- `503 Service Unavailable`: graph loader is disabled, failed, or not configured.

All error responses should include:

```json
{
  "error": "domain_graph_unavailable",
  "message": "V3 domain graph fixtures are not loaded.",
  "source": {
    "productionData": false
  }
}
```

### Read-only boundary

The API must not:

- mutate fixtures;
- create incidents;
- update decisions;
- affect risk, RUL, telemetry, alerts, agent decisions, guardrails, or audit state;
- hide fictional fixture markers;
- infer real customer or carrier integrations.

## Migration Path

1. Docs fixtures: keep `docs/fixtures/v3/` as the source of Phase 2B reference data.
2. Ontology-service resources: copy fixtures into `ontology-service/src/main/resources/v3/fixtures/` only when adding a disabled-by-default or local/test-profile loader.
3. Read-only loader: parse YAML, validate references, build immutable node/edge maps, expose health/status, and fail closed on invalid required references.
4. BFF enrichment: let console-bff call read-only graph APIs for shipment, customer impact, incident, and lane context.
5. UI enrichment: add missing-context-aware views in Analytics, Decision Center, Copilot, and future Incident pages.
6. Future graph database: introduce only if query complexity, scale, effective-dating, or enterprise integration evidence justifies it.

## Implementation Scaffold Decision

No ontology-service code or resource scaffold is added in Phase 2C.

Rationale:

- The V3 fixture set currently lives outside runtime resources by design.
- Several Phase 2B entities, including Shipment, Incident, Replay Run, Recommendation, Approval, and Audit Event references, do not yet have service-owned runtime models in ontology-service.
- Adding partial endpoints now would imply query behavior before validation, ownership, and missing-context semantics are tested.
- A documentation-only design keeps the boundary honest and avoids changing V2 behavior.

The safe first implementation in a later slice should be a read-only fixture validator and in-memory graph builder with no public endpoint until validation tests pass.

## Risks

- Over-modeling: adding graph nodes and edges that do not answer operator questions.
- Fake precision: implying exact customer, SLA, facility, or carrier linkage when the source is fictional or missing.
- Stale fixtures: reference data drifting away from implementation and tests.
- Production-claim leakage: presenting fictional Miami-Dade fixture data as real operational integration.
- Runtime coupling too early: letting graph context influence decision, risk, RUL, alert, or guardrail behavior before governance exists.
- Data ownership confusion: making ontology-service appear to own operational records that belong to shipment, decision, alert, audit, replay, or external systems.
- Unbounded query scope: creating expensive multi-hop query patterns before actual operator workflows require them.

## Phase 2C Acceptance Criteria

- The path from fixtures to read-only graph queries is clear.
- No production graph database is introduced.
- No business decision behavior changes.
- Future Decision Context, Analytics enrichment, and Copilot grounding have a shared query design.
- Fictional fixtures remain clearly separated from real operational data.
- The first implementation step is small: validate and load fixtures into an immutable in-memory graph before exposing endpoints.
