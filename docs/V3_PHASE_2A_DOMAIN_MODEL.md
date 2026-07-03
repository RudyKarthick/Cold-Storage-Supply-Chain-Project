# V3 Phase 2A Domain Model

Status: design-only. This document does not define implemented runtime behavior, service changes, schema changes, API changes, or customer integrations.

## Purpose

Phase 2A defines the business domain model and knowledge graph design that future V3 implementation should follow. The goal is practical operational intelligence: connect telemetry, risk, decisions, alerts, approvals, replay evidence, and business context so an operator can answer why something matters, who is affected, what action was taken, and whether the incident can be reproduced.

This is not an academic graph model. Every entity and relationship below must support an operator, engineering, audit, or business-impact question.

## Modeling Rules

- Keep V2 behavior stable. The graph is initially read-only and should not drive risk, RUL, agent, guardrail, or alert behavior until a later implementation phase explicitly approves that change.
- Model only relationships that answer operational questions.
- Do not claim real customer, carrier, warehouse, weather, traffic, ERP, TMS, or WMS integrations until implemented and verified.
- Preserve event-driven service ownership. The graph should join context; it should not become a hidden replacement for service-owned data.
- Treat missing context as a first-class state. Unknown customer, lane, SLA, shipment, or facility linkage should be visible rather than guessed.

## Entity Model

| Entity | Business meaning | Key fields | Relationships | V2 status | Operational importance |
| --- | --- | --- | --- | --- | --- |
| Customer | Organization receiving or owning cold-chain service obligations. | `customerId`, `name`, `priority`, `segment`, `contactPolicy`, `defaultSlaPolicyId` | Owns Shipments; governed by SLA Policies; associated with Incidents and customer-impact views. | Partially exists through config-backed customer/business-rule metadata. | Prioritizes response by business impact, customer tier, and SLA exposure. |
| Shipment | Business movement of cold-chain goods from origin to destination. | `shipmentId`, `customerId`, `containerIds`, `commodityIds`, `laneId`, `originFacilityId`, `destinationFacilityId`, `plannedDeparture`, `plannedArrival`, `shipmentValue`, `status` | Uses Containers; carries Commodities; follows a Transport Lane; governed by SLA Policy; handled by Carrier; may have Incidents. | New for V3 as an explicit business aggregate. | Converts container telemetry into business impact: which shipment, value, ETA, and customer are at risk. |
| Container | Physical reefer or cold-storage container being tracked. | `containerId`, `carrierId`, `deviceIds`, `currentRiskState`, `currentLocation`, `lastSeen`, `activeShipmentId` | Used by Shipment; has Devices; produces Risk States, Alerts, Decisions, and Incidents. | Exists/partially exists through fleet views, telemetry, and ontology container metadata. | Primary operational asset that operators monitor and act on. |
| Device | Sensor or gateway reporting telemetry from a container. | `deviceId`, `containerId`, `deviceType`, `firmwareVersion`, `batteryStatus`, `lastSeen`, `healthStatus` | Attached to Container; reports Telemetry; can contribute to telemetry-loss Incidents. | Exists as telemetry/device context in V2 foundations. | Determines whether risk is cargo-related or instrumentation/connectivity-related. |
| Commodity | Perishable product or product family with thermal sensitivity. | `commodityId`, `name`, `thermalProfileId`, `allowedTemperatureRange`, `humidityRange`, `sensitivityClass`, `shelfLifeHours` | Carried by Shipment; governed by thermal profile; influences RUL and risk interpretation. | Exists/partially exists through ontology commodities and thermal profiles. | Defines what temperature, humidity, and excursion duration mean for product quality. |
| SLA Policy | Service commitment defining response, temperature, escalation, and notification expectations. | `slaPolicyId`, `customerId`, `priority`, `maxExcursionDuration`, `responseTimeMinutes`, `escalationRules`, `notificationRules` | Governs Customer and Shipment; informs Decision Context and customer-impact views. | Partially exists through config-backed SLA policy metadata. | Explains which business commitment is at risk and how quickly action is required. |
| Transport Lane | Planned route or route pattern between origin and destination. | `laneId`, `originFacilityId`, `destinationFacilityId`, `mode`, `expectedDuration`, `riskTags`, `handoffFacilities` | Followed by Shipment; includes Facilities/Warehouses; associated with Carrier and Incidents. | Partially exists through config-backed lane metadata. | Supports lane risk, recurrent incident, and delay/excursion analysis. |
| Facility | Operational site such as port, cross-dock, staging area, or distribution center. | `facilityId`, `name`, `facilityType`, `location`, `capabilities`, `operatingHours`, `region` | Origin/destination or handoff point for Shipments; contains Warehouses; associated with Incidents. | Partially exists through config-backed facility metadata. | Identifies where operational intervention, handoff, or root cause may exist. |
| Warehouse | Storage location or temperature-controlled zone within a facility. | `warehouseId`, `facilityId`, `name`, `temperatureZones`, `capacityClass`, `operatingStatus` | Belongs to Facility; stores Containers or Shipments; associated with storage-related Incidents. | Partially exists through facility/warehouse metadata. | Separates in-transit risk from storage, staging, or handoff risk. |
| Carrier | Logistics provider or transport operator responsible for movement. | `carrierId`, `name`, `mode`, `contactPolicy`, `serviceRegion`, `performanceTags` | Handles Shipments; operates Containers; associated with Lanes and Incidents. | Partially exists where carrier/container identifiers are already present. | Supports accountability, escalation routing, and recurring carrier/lane analysis. |
| Operator | Human user responsible for investigation, approval, or operational response. | `operatorId`, `displayName`, `role`, `team`, `permissionProfile`, `region` | Acknowledges Alerts; approves/rejects Recommendations; creates Audit Events. | Partially exists through authentication/user context and mock operator flows. | Preserves human accountability and makes HITL decisions auditable. |
| Alert | Operator-facing signal that a container or shipment needs attention. | `alertId`, `containerId`, `shipmentId`, `riskStateId`, `severity`, `reason`, `status`, `createdAt`, `resolvedAt` | Created from Risk State; opens or updates Incident; leads to Decision; acknowledged by Operator. | Exists in notification/alert lifecycle. | Drives triage and creates the operational work queue. |
| Risk State | Current interpreted risk level for a container or shipment. | `riskStateId`, `containerId`, `shipmentId`, `level`, `transitionReason`, `confidence`, `explanation`, `timestamp` | Derived from Telemetry/RUL; creates Alerts; informs Decisions and Incidents. | Exists/partially exists through risk service outputs and explanations. | Explains whether the situation is safe, warning, critical, recovery, or telemetry-lost. |
| Decision | Agent or rule outcome deciding whether to suppress, propose, block, or execute an action. | `decisionId`, `containerId`, `shipmentId`, `alertId`, `riskStateId`, `source`, `outcome`, `confidence`, `reason`, `guardrails`, `createdAt` | Follows Alert/Risk State; may produce Recommendation; may require Approval; creates Audit Event. | Exists through agent decision ledger. | Documents what the system recommended or suppressed and why. |
| Recommendation | Proposed operational action or response option. | `recommendationId`, `decisionId`, `actionType`, `target`, `expectedImpact`, `constraints`, `requiresApproval` | Produced by Decision; may require Approval; may affect Incident timeline. | Partially exists as proposed action/decision metadata. | Allows future comparison of response options without automatically acting. |
| Approval | Human-in-the-loop authorization for a recommendation or action. | `approvalId`, `recommendationId`, `decisionId`, `operatorId`, `status`, `approvedAt`, `rejectedAt`, `comment` | Granted or rejected by Operator; creates Audit Event; updates Incident timeline. | Partially exists through HITL/pending approval workflows. | Ensures sensitive actions remain human-controlled and auditable. |
| Audit Event | Immutable or append-only record of important actions and state transitions. | `auditEventId`, `eventType`, `actorType`, `actorId`, `entityType`, `entityId`, `payloadHash`, `previousHash`, `timestamp` | Created by Alerts, Decisions, Approvals, Replay Runs, and Operator actions. | Exists through audit service and lineage concepts. | Provides compliance evidence and reconstructable operational history. |
| Replay Run | Controlled reproduction of an incident or scenario. | `replayRunId`, `scenarioId`, `incidentId`, `source`, `eventCount`, `startedAt`, `completedAt`, `result`, `notes` | Reproduces Incident; links to simulator/replay evidence; may support regression tests. | Partially exists through replay runner metadata and fixtures, not as persisted graph entity. | Lets engineering prove whether an incident can be replayed and used for regression learning. |
| Incident | Business-level case tying alerts, risk, decisions, approvals, and replay evidence together. | `incidentId`, `customerId`, `shipmentId`, `containerId`, `laneId`, `facilityId`, `status`, `severity`, `openedAt`, `resolvedAt`, `rootCause` | Contains Alerts, Risk States, Decisions, Recommendations, Approvals, Audit Events, and Replay Runs. | New for V3 as an explicit aggregate. | Gives operators and managers one lifecycle view from detection to resolution and learning. |

Telemetry is an existing event/read-model concept and is intentionally not promoted to a V3 business entity in Phase 2A. It remains the measurement stream that Devices report and that RUL/risk logic consumes.

## Relationship Map

Core business relationships:

- Customer -> owns Shipment
- Customer -> governed by SLA Policy
- Shipment -> uses Container
- Shipment -> carries Commodity
- Shipment -> follows Transport Lane
- Shipment -> handled by Carrier
- Shipment -> starts at Facility
- Shipment -> ends at Facility
- Shipment -> may be stored in Warehouse
- Facility -> contains Warehouse
- Transport Lane -> includes Facility or Warehouse handoffs

Operational event relationships:

- Container -> has Device
- Device -> reports Telemetry
- Telemetry -> contributes to RUL prediction
- Telemetry -> contributes to Risk State
- RUL prediction -> contributes to Risk State
- Risk State -> creates Alert
- Alert -> opens or updates Incident
- Alert -> leads to Decision
- Decision -> may produce Recommendation
- Decision -> may require Approval
- Recommendation -> may require Approval
- Operator -> grants or rejects Approval
- Approval -> creates Audit Event
- Decision -> creates Audit Event
- Incident -> contains Alert, Risk State, Decision, Recommendation, Approval, and Audit Event
- Replay Run -> reproduces Incident
- Replay Run -> creates Audit Event

Analysis relationships:

- Incident -> affects Customer
- Incident -> affects Shipment
- Incident -> occurs on Transport Lane
- Incident -> occurs at or near Facility/Warehouse when known
- Incident -> involves Carrier
- Incident -> can be compared with previous Incidents by Customer, Lane, Facility, Carrier, Container, Commodity, or SLA Policy

## Decision Context Object Proposal

Future decision intelligence should use a read-only Decision Context object assembled from service-owned data. It should not become the system of record. It should make missing data explicit.

Proposed fields:

| Field | Meaning |
| --- | --- |
| `decisionContextId` | Generated identifier for this assembled context snapshot. |
| `createdAt` | Time the context was assembled. |
| `decisionRef` | Decision, alert, risk state, and incident identifiers. |
| `shipmentContext` | Shipment, value, planned timing, status, and customer linkage when known. |
| `customerContext` | Customer priority, SLA relationship, and escalation expectations. |
| `containerContext` | Container, carrier, current location, last seen time, and device linkage. |
| `commodityContext` | Thermal profile, allowed range, humidity range, sensitivity, and shelf-life assumptions. |
| `telemetrySummary` | Recent temperature, humidity, location, door, loss, duplicate, and out-of-order signals. |
| `rulSummary` | Remaining useful life estimate, uncertainty, fallback state, and model/deterministic source. |
| `riskContext` | Current and previous risk state, transition reason, hysteresis counters, and recovery status. |
| `slaImpact` | SLA policy at risk, response-time expectation, and breach likelihood when data exists. |
| `laneContext` | Transport lane, planned route, expected duration, known handoff points, and route risk tags. |
| `facilityContext` | Facility or warehouse currently involved, if known. |
| `carrierContext` | Carrier responsible for current movement or handoff. |
| `historicalContext` | Previous incidents for customer, lane, container, commodity, carrier, or facility. |
| `operatorContext` | Prior acknowledgements, approvals, rejections, and actions for this incident. |
| `externalContextFuture` | Placeholder for future weather, traffic, port, or regulatory feeds. |
| `evidenceRefs` | Links to source service records, audit events, replay runs, and citations. |
| `missingContext` | Explicit list of unavailable fields or unsupported relationships. |
| `claimBoundary` | Text explaining what the context can and cannot prove. |

This object is the bridge between the knowledge graph and Phase 4 decision intelligence. It can support richer recommendations later without changing current decision generation behavior.

## Operational Questions

The graph should answer these questions without requiring operators to manually stitch together multiple service screens:

- Why is this shipment critical?
- Which high-priority customers are affected?
- Which SLA is at risk?
- Which facility or lane is involved?
- What decision was made and why?
- Was the action approved?
- Who approved or rejected the action?
- What audit evidence exists for the decision?
- Can this incident be replayed?
- Has this customer, lane, container, carrier, facility, commodity, or SLA had similar incidents before?
- Is this a cargo-quality issue, telemetry/device issue, lane issue, facility issue, or operational handoff issue?
- What context is missing before an operator can trust the recommendation?

## Proposed Read-Only Query Patterns

These are future API/query patterns only. They are not implemented in Phase 2A.

| Query pattern | Proposed shape | Purpose |
| --- | --- | --- |
| Get shipment context | `GET /domain/shipments/{shipmentId}/context` | Show customer, SLA, commodity, lane, container, carrier, risk, alert, and incident context for one shipment. |
| Get decision context | `GET /domain/decisions/{decisionId}/context` | Assemble the Decision Context object for a single decision. |
| Get customer impact | `GET /domain/customers/{customerId}/impact?status=active` | Show active shipments, open incidents, SLA exposure, and priority impact for a customer. |
| Get incident timeline | `GET /domain/incidents/{incidentId}/timeline` | Show ordered telemetry/risk/alert/decision/approval/audit/replay events for one incident. |
| Get lane risk view | `GET /domain/lanes/{laneId}/risk-view` | Show active shipments, incidents, facilities, carriers, and recurring risk on a lane. |
| Get facility risk view | `GET /domain/facilities/{facilityId}/risk-view` | Show containers, shipments, incidents, warehouse zones, and handoff risk at a facility. |
| Get replay-linked incident context | `GET /domain/replay-runs/{replayRunId}/incident-context` | Link replay evidence to the incident it reproduces and the decisions it exercises. |

All query responses should include explicit `missingContext` or `unsupportedLinkages` sections when the graph cannot prove a relationship.

## Phase 2 Implementation Sequencing

Phase 2A: Design only

- Produce this business-domain and graph relationship design.
- Align future implementation around operator questions.
- Do not change runtime behavior.

Phase 2B: Read-only domain fixtures/config

- Add representative Customer, Shipment, Commodity, Carrier, Lane, Facility, Warehouse, SLA, Operator, Incident, and Replay Run fixture/config data.
- Keep fixtures small and honest.
- Do not connect fixtures to runtime decision logic.
- Current Phase 2B fixture documentation lives in `docs/V3_PHASE_2B_DOMAIN_FIXTURES.md`; fixture files live under `docs/fixtures/v3/`.

Phase 2C: Graph query service or ontology extension

- Decide whether to evolve ontology-service or add a separate graph query boundary.
- Implement read-only context queries.
- Preserve service-owned data and compatibility boundaries.
- Current Phase 2C design lives in `docs/V3_PHASE_2C_GRAPH_QUERY_DESIGN.md`; it recommends ontology-service plus validated in-memory YAML loading first, with graph database adoption deferred.

Phase 2D: Decision-to-domain linkage

- Add explicit links from decision records to shipment/customer/lane/SLA/facility context where data exists.
- Do not infer business relationships from container IDs alone unless the relationship source is explicit.
- Add tests for missing, stale, and conflicting linkages.

Phase 2E: UI enrichment

- Enrich Decision Center, Analytics, Copilot, and Incident views with graph-backed context.
- Label unavailable context clearly.
- Keep existing V2 pages operational when graph context is absent.

## Risks And Boundaries

- Over-modeling: avoid adding entities or edge types that do not answer an operational question.
- False precision: do not infer customer, shipment, SLA, facility, or lane context when no verified linkage exists.
- Product-claim inflation: do not claim real customer integrations, real ERP/TMS/WMS connectivity, or production knowledge graph capability before implementation.
- Runtime coupling: do not make risk, RUL, telemetry, agent, guardrail, or alert behavior depend on the graph in the first implementation slices.
- Graph ownership confusion: the graph is a read-oriented context layer, not the source of truth for all services.
- Privacy and security: future customer/shipment value fields require role-based access rules before production use.
- Data freshness: graph responses must expose source timestamps and missing/stale data states.
- Replay boundaries: replay-linked incidents must remain test/reproduction evidence unless produced from verified historical data.

## Phase 2A Acceptance Criteria

- The domain model is understandable by engineering, product, and operations stakeholders.
- Every relationship supports a business or operator question.
- The Decision Context proposal can become a future read-only contract.
- Missing context is treated honestly rather than filled with mock or inferred business data.
- No source code, runtime behavior, schemas, APIs, or Docker configuration are changed by Phase 2A.
