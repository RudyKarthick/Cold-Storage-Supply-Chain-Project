# V3 Phase 2B Domain Fixtures

Status: read-only fixture/config documentation. These files are not loaded by runtime services and do not change V2 or V3 behavior.

## Purpose

Phase 2B adds a small fictional domain fixture set that future knowledge graph and domain-context work can use for design, tests, and demos. The fixtures turn the Phase 2A model into concrete sample data while preserving the rule that graph/query behavior is not implemented yet.

The fixtures use Miami-Dade as the reference operating environment, but they do not represent real customers, carriers, facilities, integrations, incidents, or operational data.

## Fixture Location

Fixtures are stored under:

`docs/fixtures/v3/`

This location was chosen instead of `ontology-service/src/main/resources/v3/` because Phase 2B is intentionally not wired into runtime loading. Keeping the files under `docs/fixtures` makes the no-op boundary explicit: they are reference fixtures for future graph/query implementation, not service configuration currently consumed by ontology-service.

Future phases may migrate or copy selected files into service-owned resource folders after a read-only loader, validation tests, and API boundary are designed.

## Fixture Files

| File | Purpose |
| --- | --- |
| `customers.yml` | Fictional customer records with priority and default SLA linkage. |
| `sla-policies.yml` | Fictional response, escalation, and excursion policy records. |
| `commodities.yml` | Product sensitivity and thermal profile reference data. |
| `facilities.yml` | Fictional Miami-Dade airport, seaport, warehouse, cross-dock, and distribution-center sites. |
| `warehouses.yml` | Warehouse zones tied to facilities. |
| `carriers.yml` | Fictional cold-chain carrier metadata. |
| `lanes.yml` | Miami-Dade transport lanes between fictional facilities. |
| `operators.yml` | Fictional operator identities for future HITL/audit context. |
| `shipments.yml` | Fictional pharmaceutical, seafood, and frozen-grocery shipments. |
| `incidents.yml` | Fictional severe-weather and humidity incident records. |
| `replay-runs.yml` | Fictional replay-run linkage records for incident reproduction planning. |

## Fixture Scenarios

Pharmaceutical shipment:

- Customer: `cust-biscayne-pharma`
- Shipment: `shp-pharma-001`
- Commodity: `cmd-pharma-vaccine`
- SLA: `sla-pharma-critical`
- Lane: `lane-mia-air-doral-pharma`
- Incident: `inc-hurricane-pharma-001`
- Replay run: `replay-v3-hurricane-pharma-001`

Seafood shipment:

- Customer: `cust-atlantic-seafood`
- Shipment: `shp-seafood-001`
- Commodity: `cmd-fresh-seafood`
- SLA: `sla-seafood-standard`
- Lane: `lane-portmiami-medley-seafood`
- Incident: `inc-seafood-humidity-001`

Grocery/frozen-food shipment:

- Customer: `cust-sunrise-grocery`
- Shipment: `shp-frozen-grocery-001`
- Commodity: `cmd-frozen-grocery`
- SLA: `sla-frozen-grocery-standard`
- Lane: `lane-doral-homestead-frozen`

## Required Fields

These requirements are documentation-only for Phase 2B. Future loaders should enforce them with tests.

| Entity | Required fields |
| --- | --- |
| Customer | `customerId`, `name`, `priority`, `segment`, `defaultSlaPolicyId` |
| SLA Policy | `slaPolicyId`, `name`, `customerId`, `priority`, `maxExcursionDurationMinutes`, `responseTimeMinutes` |
| Commodity | `commodityId`, `name`, `thermalProfileId`, `allowedTemperatureC`, `sensitivityClass` |
| Facility | `facilityId`, `name`, `facilityType`, `region`, `location` |
| Warehouse | `warehouseId`, `facilityId`, `name`, `temperatureZones`, `operatingStatus` |
| Carrier | `carrierId`, `name`, `mode`, `serviceRegion` |
| Transport Lane | `laneId`, `name`, `originFacilityId`, `destinationFacilityId`, `defaultCarrierId`, `mode`, `expectedDurationMinutes` |
| Operator | `operatorId`, `displayName`, `role`, `permissionProfile`, `region` |
| Shipment | `shipmentId`, `customerId`, `containerIds`, `commodityIds`, `slaPolicyId`, `laneId`, `carrierId`, `originFacilityId`, `destinationFacilityId`, `plannedDeparture`, `plannedArrival`, `status` |
| Incident | `incidentId`, `customerId`, `shipmentId`, `containerId`, `laneId`, `facilityId`, `carrierId`, `slaPolicyId`, `status`, `severity`, `openedAt` |
| Replay Run | `replayRunId`, `scenarioId`, `incidentId`, `source`, `eventCount`, `result` |

## Relationship Rules

Future validation should enforce these relationship rules:

- Every `Customer.defaultSlaPolicyId` must reference an SLA policy.
- Every `SLA Policy.customerId` must reference a customer.
- Every `Warehouse.facilityId` must reference a facility.
- Every `Transport Lane.originFacilityId` and `destinationFacilityId` must reference facilities.
- Every `Transport Lane.defaultCarrierId` must reference a carrier.
- Every `Transport Lane.handoffFacilityIds[]` value must reference a facility.
- Every `Shipment.customerId` must reference a customer.
- Every `Shipment.commodityIds[]` value must reference a commodity.
- Every `Shipment.slaPolicyId` must reference an SLA policy assigned to the same customer unless a documented exception exists.
- Every `Shipment.laneId` must reference a transport lane.
- Every `Shipment.carrierId` must reference a carrier.
- Every `Shipment.originFacilityId` and `destinationFacilityId` should match the referenced lane unless a documented diversion exists.
- Every `Incident.customerId`, `shipmentId`, `laneId`, `facilityId`, `carrierId`, and `slaPolicyId` must reference existing fixture records.
- Every `Replay Run.incidentId` must reference an incident.

## Valid Reference Examples

Valid shipment-to-customer relationship:

- `shp-pharma-001.customerId` -> `cust-biscayne-pharma`

Valid shipment-to-SLA relationship:

- `shp-pharma-001.slaPolicyId` -> `sla-pharma-critical`
- `sla-pharma-critical.customerId` -> `cust-biscayne-pharma`

Valid lane-to-facility relationship:

- `lane-mia-air-doral-pharma.originFacilityId` -> `fac-mia-air-cargo`
- `lane-mia-air-doral-pharma.destinationFacilityId` -> `fac-doral-warehouse`

Valid incident-to-replay relationship:

- `replay-v3-hurricane-pharma-001.incidentId` -> `inc-hurricane-pharma-001`

## Invalid Reference Examples

These examples should fail future fixture validation:

- A shipment references `customerId: cust-real-hospital` because no such fictional fixture exists.
- A shipment references an SLA policy owned by a different customer without a documented exception.
- A lane references a facility that does not exist in `facilities.yml`.
- A replay run references an incident ID that does not exist in `incidents.yml`.
- An incident claims a real carrier, real customer, or real facility integration.

## Future Loading And Use

Phase 2C can use these fixtures in one of two ways:

1. Ontology-service extension: add a read-only loader and endpoint set if the existing ontology-service remains the best boundary for metadata and relationship lookup.
2. Graph query service: add a separate read-only graph/context service if graph traversal, timeline assembly, or cross-service ownership becomes too complex for ontology-service.

The Phase 2C design in `docs/V3_PHASE_2C_GRAPH_QUERY_DESIGN.md` recommends the ontology-service path first, using validated in-memory YAML loading under an explicit fixture/test boundary before exposing read-only endpoints. It does not introduce a production graph database.

Before any runtime loading:

- Add schema validation tests for required fields and references.
- Keep fixture loading disabled or isolated from production profiles.
- Return missing or invalid linkage as explicit errors or `missingContext`, not inferred data.
- Document whether data is fixture-only, test-only, demo-only, or production-like.

## Boundaries

- These fixtures are fictional.
- These fixtures are not real Miami-Dade operational integrations.
- These fixtures are not production customer data.
- These fixtures are not a knowledge graph implementation.
- These fixtures do not change RUL, risk, telemetry, agent, alert, guardrail, or audit behavior.
- These fixtures prepare future read-only graph/query work only.
