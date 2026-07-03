# V3 Phase 3B: Historical Prediction Data Contract

Status: planning-only data contract. No models, runtime prediction behavior, APIs, databases, feature stores, or ML libraries are introduced by this phase.

## Purpose

Phase 3B defines the historical data contract needed before V3 Predictive Intelligence can be implemented safely. The contract describes what future training and inference records should contain, how labels should be defined, how data freshness should be measured, and how leakage must be prevented.

This document is a design artifact. It does not create a feature store, expose an API, or change any existing service behavior.

## Contract Scope

Future prediction datasets should combine:

- historical telemetry features
- risk transitions
- alerts
- decisions
- approvals
- incidents
- replay runs
- shipment/customer/SLA/domain context
- labels and outcomes for prediction targets

The contract must distinguish:

- observed facts available at prediction time
- derived features computed from historical windows
- reference context such as shipment, customer, commodity, SLA, lane, facility, warehouse, and carrier
- labels known only after the prediction horizon completes
- synthetic or replay-derived rows that are not production observations

## Entity Inputs

### Historical Telemetry Features

Required fields:

- `subjectType`: `container`, `shipment`, `device`, `lane`, or `facility`
- `subjectId`
- `containerId`
- `deviceId`
- `eventWindowStart`
- `eventWindowEnd`
- `featureGeneratedAt`
- `temperatureMean`
- `temperatureMin`
- `temperatureMax`
- `temperatureVariance`
- `timeAboveLimitSeconds`
- `timeBelowLimitSeconds`
- `humidityMean`
- `humidityDeviationMean`
- `doorOpenCount`
- `telemetryCount`
- `missingTelemetrySeconds`
- `lastKnownLatitude`
- `lastKnownLongitude`
- `batteryVoltageMin`
- `sequenceGapCount`

Optional fields:

- `temperatureSlope`
- `humiditySlope`
- `distanceTraveledKm`
- `dwellTimeSeconds`
- `geofenceName`
- `telemetrySource`
- `sensorQualityScore`
- `duplicateMessageCount`
- `outOfOrderMessageCount`

Purpose: creates the measurable signal base for excursion, telemetry-loss, battery, delay, and asset-health predictions.

### Risk Transitions

Required fields:

- `riskStateId`
- `containerId`
- `previousRiskLevel`
- `newRiskLevel`
- `transitionedAt`
- `transitionReason`
- `sourceEventId`
- `riskExplanationSummary`

Optional fields:

- `hysteresisCounter`
- `recoveryCounter`
- `uncertaintyWideningApplied`
- `ruleIdentifiers`
- `thermalDoseAtTransition`

Purpose: supports labels and features for escalation, recovery, and false-positive analysis.

### Alerts

Required fields:

- `alertId`
- `containerId`
- `severity`
- `reason`
- `lifecycle`
- `createdAt`
- `sourceEventId`

Optional fields:

- `acknowledgedAt`
- `snoozedUntil`
- `resolvedAt`
- `resolutionReason`
- `operatorId`
- `linkedIncidentId`

Purpose: supports alert-volume, operator workload, resolution-time, and incident-outcome predictions.

### Decisions

Required fields:

- `decisionId`
- `containerId`
- `decidedAt`
- `outcome`
- `source`
- `reason`
- `humanApprovalRequired`

Optional fields:

- `shipmentId`
- `customerId`
- `incidentId`
- `replayRunId`
- `confidence`
- `actionType`
- `proposedAction`
- `guardrailSummary`
- `explanationSummary`
- `executedAt`
- `executionStatus`

Purpose: captures operational responses and supports future evaluation of recommendation quality.

### Approvals

Required fields:

- `approvalId`
- `decisionId`
- `requestedAt`
- `approvalStatus`

Optional fields:

- `operatorId`
- `approvedAt`
- `rejectedAt`
- `approvalReason`
- `executionOutcome`
- `timeToApprovalSeconds`

Purpose: supports human-in-the-loop response-time, workload, and action-effectiveness analysis.

### Incidents

Required fields:

- `incidentId`
- `incidentType`
- `severity`
- `openedAt`
- `status`

Optional fields:

- `shipmentId`
- `containerId`
- `customerId`
- `laneId`
- `facilityId`
- `warehouseId`
- `closedAt`
- `rootCause`
- `businessImpact`
- `lossEstimate`
- `linkedReplayRunIds`

Purpose: provides outcome anchors for spoilage, SLA breach, delay, and disruption predictions.

### Replay Runs

Required fields:

- `replayRunId`
- `scenarioId`
- `startedAt`
- `entrypoint`
- `fixtureBacked`
- `productionData`

Optional fields:

- `incidentId`
- `shipmentId`
- `containerId`
- `result`
- `eventCount`
- `dryRun`
- `simulatorSeed`
- `scenarioType`

Purpose: supports synthetic regression datasets and model-behavior testing without confusing replay evidence with production observations.

### Shipment, Customer, SLA, And Domain Context

Required fields:

- `shipmentId`
- `customerId`
- `commodityIds`
- `slaPolicyId`
- `laneId`
- `carrierId`
- `originFacilityId`
- `destinationFacilityId`
- `plannedDepartureAt`
- `plannedArrivalAt`
- `domainContextSource`
- `domainContextVersion`

Optional fields:

- `customerPriority`
- `shipmentValueBand`
- `commoditySensitivity`
- `temperatureLowerBound`
- `temperatureUpperBound`
- `humidityLowerBound`
- `humidityUpperBound`
- `warehouseId`
- `weatherRegion`
- `referenceDataWarning`

Purpose: connects operational telemetry to business impact and prevents predictions from treating all shipments as equal.

## Label And Outcome Contract

Labels must be defined after the prediction horizon closes. They must not be derived from data that would have been unavailable at prediction time.

| Prediction Target | Label Definition | Horizon Examples | Positive Outcome Example |
| --- | --- | --- | --- |
| Temperature excursion probability | Shipment/container exceeds commodity or SLA temperature bounds after prediction time and within horizon. | 30m, 2h, 4h, 24h | `temperatureExcursionOccurred=true` |
| Shipment delay probability | Actual arrival or handoff occurs after planned or SLA time. | 4h, 12h, 24h | `shipmentDelayed=true` |
| SLA breach probability | SLA term is violated by temperature, timing, notification, or handling outcome. | 4h, 24h, trip-end | `slaBreached=true` |
| Spoilage risk | QA disposition, incident outcome, or product-quality proxy indicates spoilage or rejection. | trip-end, 48h | `spoilageOccurred=true` |
| Compressor failure probability | Maintenance, telemetry, or incident record confirms refrigeration failure/underperformance. | 24h, 7d | `compressorFailure=true` |
| Asset degradation | Asset health score worsens or maintenance threshold is crossed. | 7d, 30d | `assetDegraded=true` |
| Battery depletion | Device battery falls below operational threshold. | 4h, 24h, 7d | `batteryBelowThreshold=true` |
| Communication loss | Telemetry missing interval exceeds configured threshold. | 30m, 2h, 24h | `communicationLoss=true` |
| Customer impact severity | Incident or SLA outcome crosses customer-impact threshold. | trip-end, 48h | `customerImpactSeverity=HIGH` |
| Facility congestion | Dwell or handoff delays exceed facility threshold. | 4h, 24h | `facilityCongested=true` |
| Lane disruption | Lane-level delay/risk event exceeds threshold. | 4h, 24h, 72h | `laneDisrupted=true` |
| Weather disruption | Weather-linked incident, reroute, delay, or facility closure occurs. | 24h, 72h | `weatherDisruption=true` |
| Operator workload | Alert/decision queue exceeds shift capacity threshold. | 1h, shift | `operatorQueueOverloaded=true` |

Each label row should include:

- `labelName`
- `labelValue`
- `labelObservedAt`
- `predictionHorizonStart`
- `predictionHorizonEnd`
- `labelSource`
- `labelQuality`
- `censoringFlag`
- `outcomeUnavailableReason`

## Feature Windows

Future feature rows should support multiple windows so short-term instability and longer-term degradation can both be represented.

Recommended windows:

- `5m`: acute telemetry movement and communication loss
- `15m`: early excursion signal and door-open effects
- `30m`: risk-transition context
- `1h`: operator workload and route progression
- `4h`: shipment delay and SLA risk
- `24h`: lane/facility/weather disruption
- `7d`: asset degradation and maintenance risk
- `30d`: strategic trends and carrier/facility reliability

Each feature must declare:

- source fields
- aggregation method
- window start/end
- generated timestamp
- whether it is usable for training, inference, or both

## Data Freshness Requirements

Freshness expectations:

- telemetry features: generated within 1-5 minutes for operational inference
- alert/decision/approval features: updated within 1-5 minutes for operator workflows
- shipment/SLA/domain context: refreshed on shipment change or at least daily for reference data
- weather/facility/lane context: refreshed according to source volatility, usually hourly or faster for disruptions
- maintenance history: refreshed at least daily or after maintenance event ingestion
- replay/synthetic fixtures: versioned and immutable once used for regression evidence

Rows must include:

- `sourceUpdatedAt`
- `featureGeneratedAt`
- `dataFreshnessSeconds`
- `stalenessStatus`: `FRESH`, `STALE`, `MISSING`, or `UNKNOWN`

Predictions should degrade or refuse when critical inputs are stale or missing.

## Leakage-Prevention Rules

Leakage rules are mandatory:

- Do not use labels, outcomes, or post-horizon events as input features.
- Do not use alert resolution fields for predictions generated before resolution.
- Do not use approval/execution outcome fields before they occur.
- Do not use actual arrival time for pre-arrival delay prediction.
- Do not use incident closure/root-cause fields before the incident is closed.
- Do not mix replay/synthetic rows with production rows without an explicit `dataOrigin`.
- Do not use fixture-backed Phase 2 domain data as if it were verified production context.
- Do not train on rows where the label was created from the same deterministic rule being predicted unless the target is explicitly rule-reproduction.
- Maintain time-aware train/validation/test splits to avoid future-to-past contamination.

Every dataset should include:

- `asOfTimestamp`
- `dataOrigin`: `PRODUCTION`, `REPLAY`, `SIMULATED`, `FIXTURE`, or `UNKNOWN`
- `leakageCheckVersion`
- `excludedFromTrainingReason`

## Training Vs Inference Boundary

Training rows may include:

- observed historical features before `asOfTimestamp`
- reference context valid at `asOfTimestamp`
- labels/outcomes after the horizon closes
- replay/simulator metadata when explicitly marked synthetic

Inference rows may include:

- current and historical features available at request time
- reference context available at request time
- data-quality and staleness markers
- no labels
- no future events
- no post-decision outcomes

The same feature definitions should be used for both training and inference where possible. Differences must be documented as training-only or inference-only fields.

## Synthetic Fixture Strategy

Synthetic data is useful for pipeline validation but cannot prove production predictive quality.

Future synthetic fixtures should:

- use deterministic seeds
- include explicit `dataOrigin=SIMULATED` or `dataOrigin=REPLAY`
- preserve telemetry schema compatibility
- link to replay runs where relevant
- include known labels for regression testing
- avoid real customer, carrier, facility, or shipment claims
- remain separate from production training data

Recommended synthetic fixture sets:

- normal shipment
- temperature excursion
- telemetry loss
- battery depletion
- delayed shipment
- SLA breach
- facility congestion
- hurricane disruption
- compressor degradation
- operator workload spike

## Validation Rules

Dataset validation should check:

- required fields are present
- IDs use known entity formats
- timestamps are parseable and ordered
- `eventWindowStart <= eventWindowEnd <= asOfTimestamp` for input features
- label timestamps occur after the prediction horizon starts
- feature rows do not include post-horizon outcomes
- `dataOrigin` is present and valid
- fixture/synthetic rows are clearly separated from production rows
- domain context has source/version metadata
- feature windows are from the approved set
- numeric fields are within plausible ranges
- null optional fields are represented consistently
- labels include quality/censoring markers
- leakage checks have been recorded

Validation failures should be readable and actionable, similar to Phase 2 fixture validation.

## Future Implementation Sequence

Phase 3B should remain a contract until implementation is explicitly approved.

Recommended sequence:

1. Confirm prediction targets and owners from Phase 3A.
2. Define a versioned prediction dataset schema in docs.
3. Add small synthetic CSV/JSON fixtures for contract validation only.
4. Add dataset validator tests without adding a database.
5. Add offline dataset builder from replay/simulator outputs.
6. Add historical feature extraction from existing persisted events only after source ownership is clear.
7. Add read-only feature inspection tooling.
8. Add training/evaluation split definitions and leakage checks.
9. Only then consider a feature store or persistence layer if dataset size, latency, and ownership justify it.

## Non-Goals For Phase 3B

Phase 3B does not:

- implement models
- train models
- change runtime prediction behavior
- expose APIs
- add a feature-store database
- introduce ML libraries
- alter event schemas
- modify RUL, risk, telemetry, agent, or guardrail behavior
- claim production prediction quality

Phase 3B is complete when future implementation can validate whether a proposed dataset is fit for prediction work without relying on undocumented assumptions.
