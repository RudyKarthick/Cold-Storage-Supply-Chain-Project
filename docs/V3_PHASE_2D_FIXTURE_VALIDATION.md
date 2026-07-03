# V3 Phase 2D Fixture Validation

Status: fixture validation foundation only. This phase does not expose REST endpoints, load fixtures automatically, introduce persistence, introduce Neo4j, or change runtime business behavior.

## Purpose

Phase 2D adds a small validation layer for the fictional V3 domain fixtures under `docs/fixtures/v3/`. The validator ensures fixture data is internally consistent before any future read-only graph loader or query API uses it.

This is not production runtime logic. The validator is isolated from Spring runtime behavior and is invoked only by tests.

## Implementation Boundary

The validation module lives in ontology-service because ontology-service is the expected first boundary for future domain metadata and graph-context loading.

Current implementation:

- `ontology-service/src/main/java/com/cco/ontology/fixture/V3DomainFixtureLoader.java`
- `ontology-service/src/main/java/com/cco/ontology/fixture/V3DomainFixtureValidator.java`
- `ontology-service/src/main/java/com/cco/ontology/fixture/V3DomainFixtureSet.java`
- `ontology-service/src/main/java/com/cco/ontology/fixture/V3FixtureValidationResult.java`
- `ontology-service/src/main/java/com/cco/ontology/fixture/V3FixtureValidationError.java`

These classes are plain Java classes. They are not Spring beans, controllers, repositories, scheduled jobs, startup hooks, or runtime configuration loaders.

## Supported Fixture Types

The validator currently understands:

- customers
- SLA policies
- commodities
- facilities
- warehouses
- carriers
- transport lanes
- operators
- shipments
- incidents
- replay runs

Operators are validated for required fields and duplicate IDs, but they are not treated as orphaned when unused. Approval and audit fixtures do not exist yet, so operator linkage will be validated in a later phase.

## Validation Rules

Required fields:

- Customer: `customerId`, `name`, `priority`, `segment`, `defaultSlaPolicyId`
- SLA Policy: `slaPolicyId`, `name`, `customerId`, `priority`, `maxExcursionDurationMinutes`, `responseTimeMinutes`
- Commodity: `commodityId`, `name`, `thermalProfileId`, `allowedTemperatureC`, `sensitivityClass`
- Facility: `facilityId`, `name`, `facilityType`, `region`, `location`
- Warehouse: `warehouseId`, `facilityId`, `name`, `temperatureZones`, `operatingStatus`
- Carrier: `carrierId`, `name`, `mode`, `serviceRegion`
- Transport Lane: `laneId`, `name`, `originFacilityId`, `destinationFacilityId`, `defaultCarrierId`, `mode`, `expectedDurationMinutes`
- Operator: `operatorId`, `displayName`, `role`, `permissionProfile`, `region`
- Shipment: `shipmentId`, `customerId`, `containerIds`, `commodityIds`, `slaPolicyId`, `laneId`, `carrierId`, `originFacilityId`, `destinationFacilityId`, `plannedDeparture`, `plannedArrival`, `status`
- Incident: `incidentId`, `customerId`, `shipmentId`, `containerId`, `laneId`, `facilityId`, `carrierId`, `slaPolicyId`, `status`, `severity`, `openedAt`
- Replay Run: `replayRunId`, `scenarioId`, `incidentId`, `source`, `eventCount`, `result`

Relationship rules:

- `Customer.defaultSlaPolicyId` must reference an existing SLA policy.
- `SlaPolicy.customerId` must reference an existing customer.
- `Warehouse.facilityId` must reference an existing facility.
- `TransportLane.originFacilityId` and `destinationFacilityId` must reference existing facilities.
- `TransportLane.defaultCarrierId` must reference an existing carrier.
- `TransportLane.handoffFacilityIds[]` must reference existing facilities.
- `Shipment.customerId` must reference an existing customer.
- `Shipment.slaPolicyId` must reference an existing SLA policy.
- `Shipment.slaPolicyId` must belong to the same customer as `Shipment.customerId`.
- `Shipment.commodityIds[]` must reference existing commodities.
- `Shipment.laneId` must reference an existing lane.
- `Shipment.carrierId` must reference an existing carrier.
- `Shipment.originFacilityId` and `destinationFacilityId` must reference existing facilities.
- Shipment origin/destination should match the referenced lane unless a future diversion model documents an exception.
- `Incident.customerId`, `shipmentId`, `laneId`, `facilityId`, `carrierId`, and `slaPolicyId` must reference existing records.
- Incident customer, lane, carrier, and SLA should match the linked shipment.
- `ReplayRun.incidentId` must reference an existing incident.

Integrity rules:

- IDs must be unique within each fixture type.
- Missing required fields fail validation.
- Missing references fail validation.
- Invalid relationships fail validation.
- Orphan reference entities fail validation when they should be connected to supported fixture relationships.

## Error Reporting

Validation errors are readable and intended for fast fixture repair.

Examples:

- `Missing customer: customer-002 referenced by shipment shipment-17`
- `Duplicate shipment id: shipment-104`
- `Missing SLA: gold-tier-x referenced by shipment shipment-17`
- `Missing facility: mia-hub-east referenced by lane lane-1`
- `Orphan commodity: cmd-unused is not referenced by any supported fixture relationship`

Each error also includes a machine-readable code such as:

- `required_field`
- `duplicate_id`
- `missing_reference`
- `invalid_relationship`
- `orphan_entity`

## Tests

The Phase 2D tests cover:

- valid `docs/fixtures/v3/` fixtures pass;
- duplicate IDs fail;
- missing references fail;
- invalid SLA/customer relationships fail;
- orphan entities fail.

Small invalid fixture sets live under:

`ontology-service/src/test/resources/v3-fixtures/`

## Future Loader Integration

Phase 2E or a later Phase 2 implementation can reuse the validator before introducing a read-only loader:

1. Copy or package selected fixtures into ontology-service resources under a fixture/test profile.
2. Load YAML into immutable in-memory maps.
3. Run `V3DomainFixtureValidator`.
4. Fail closed if validation fails.
5. Expose read-only graph query endpoints only after validation and API tests exist.

The validator should remain a precondition for future read-only loading. It should not become a decision engine.

## Limitations

- The validator checks fixture integrity, not production data quality.
- It does not validate real customer, carrier, facility, ERP, TMS, WMS, weather, traffic, or IoT integrations.
- It does not validate alert, approval, recommendation, or audit payloads because those fixtures are not modeled yet.
- It does not execute graph queries.
- It does not persist data.
- It does not run automatically in the application.

## Ownership Boundaries

- Fixture validation belongs to ontology-service only as a future metadata/graph-context foundation.
- Operational state remains owned by the existing services that produce it.
- RUL, risk, telemetry, agent decisions, guardrails, alerts, and audit behavior are unchanged.
- Fictional fixture data must remain clearly labeled and must not be presented as real operational integration evidence.
