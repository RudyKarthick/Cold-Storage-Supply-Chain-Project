# V3 Phase 2E Read-Only Domain Loader

Status: internal loader foundation only. This phase does not expose REST endpoints, does not load fixtures automatically at application startup, does not persist graph data, and does not change runtime business behavior.

## Purpose

Phase 2E adds a safe in-memory domain graph foundation inside ontology-service. It converts already validated V3 fixture data into immutable lookup maps and context objects that future read-only graph query APIs can use.

This is still not a production knowledge graph. It is a bridge between Phase 2D fixture validation and a future Phase 2F read-only query API.

## What Was Added

The following plain Java classes were added under `ontology-service/src/main/java/com/cco/ontology/fixture/`:

- `V3DomainGraphLoader`: validates fixtures before graph assembly.
- `V3DomainGraph`: immutable in-memory lookup and context assembly layer.
- `V3FixtureSourceMetadata`: fixture source/version marker.
- `V3DomainGraphValidationException`: validation failure before graph assembly.
- `V3ShipmentContext`: assembled shipment context.
- `V3CustomerImpact`: assembled customer impact view.
- `V3IncidentTimeline`: assembled incident timeline view.
- `V3ReplayLinkedIncidentContext`: assembled replay-to-incident context.
- `V3TimelineEntry`: internal timeline item.
- `V3UnresolvedReference`: explicit missing/unresolved relationship marker.

These classes are not Spring beans, controllers, repositories, scheduled jobs, or startup hooks.

## Relationship To Phase 2D Validation

Phase 2E depends on Phase 2D validation. `V3DomainGraphLoader` runs `V3DomainFixtureValidator` before building a graph. Invalid fixtures throw `V3DomainGraphValidationException`, so broken data cannot be assembled into a domain graph.

The graph loader validates first, then builds read-only maps for:

- customers
- shipments
- commodities
- SLA policies
- lanes
- facilities
- warehouses
- carriers
- incidents
- replay runs

## Internal Lookup Methods

The in-memory graph supports safe lookup methods:

- `findCustomer(customerId)`
- `findShipment(shipmentId)`
- `findCommodity(commodityId)`
- `findSlaPolicy(slaPolicyId)`
- `findLane(laneId)`
- `findFacility(facilityId)`
- `findWarehouse(warehouseId)`
- `findCarrier(carrierId)`
- `findIncident(incidentId)`
- `findReplayRun(replayRunId)`

Missing IDs return `Optional.empty()`.

## Internal Context Assembly

The graph supports internal context assembly methods:

- `getShipmentContext(shipmentId)`
- `getCustomerImpact(customerId)`
- `getIncidentTimeline(incidentId)`
- `getReplayLinkedIncidentContext(replayRunId)`

These methods are not exposed over HTTP. They assemble fixture-backed context only for tests and future API design.

Context objects include:

- found linked entities;
- missing/unresolved references where applicable;
- relationship metadata through linked fixture records;
- fixture source/version metadata;
- explicit `productionData=false` source marker.

## Why No Endpoint Is Exposed Yet

No REST endpoint is exposed in Phase 2E because:

- fixture data is fictional;
- the query API contract has not been finalized in implementation;
- authorization and production-data boundaries are not yet defined;
- BFF/UI consumers should not depend on this internal layer until Phase 2F;
- runtime services should remain unaffected by V3 fixture experiments.

## Future Phase 2F Query API Preparation

Phase 2F can build on this foundation by:

1. deciding whether fixtures remain docs-only or are copied into test/main resources behind an explicit profile;
2. adding a disabled-by-default or test-profile loader boundary;
3. exposing read-only endpoints only after API tests exist;
4. returning context objects with `missingContext` and source metadata;
5. adding BFF and UI enrichment after endpoint contracts are stable.

## Limitations

- No graph database is used.
- No persistence is added.
- No REST API is added.
- No automatic runtime loading exists.
- No decision, risk, RUL, telemetry, alert, guardrail, BFF, or frontend behavior changes.
- Alert, recommendation, approval, and audit fixture payloads are still referenced but not modeled as full fixture entities.
- The loader is intended for fictional fixture data and test-driven future query design only.

## Safety Boundaries

- Fictional fixture data must remain clearly marked.
- Invalid fixtures fail before graph assembly.
- Missing lookups return empty results safely.
- Context assembly must not infer relationships that are not present in the fixtures.
- Future API work must remain read-only until a separate implementation plan approves broader behavior.
