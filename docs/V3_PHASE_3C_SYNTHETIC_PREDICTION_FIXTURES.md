# V3 Phase 3C: Synthetic Prediction Fixtures

Status: documentation and fixture-data slice only. No models, runtime prediction behavior, APIs, databases, feature stores, or ML libraries are introduced by this phase.

## Purpose

Phase 3C adds a small fictional prediction dataset aligned with the Phase 3B historical prediction data contract. The goal is to make future prediction work testable against concrete rows before any model, API, or feature store is introduced.

The fixtures are stored under:

```text
docs/fixtures/v3/prediction/
```

They are synthetic reference data for planning, parser validation, leakage-rule design, future dataset-builder tests, and UI/model-contract discussions.

## Scenario Coverage

The fixture set uses a Miami-Dade reference environment and includes six fictional shipments:

| Scenario | Shipment ID | Purpose |
| --- | --- | --- |
| Normal shipment | `shp-pred-normal-001` | Baseline safe journey with no positive labels. |
| Warning shipment | `shp-pred-warning-001` | Early temperature/humidity warning without confirmed spoilage. |
| Critical shipment | `shp-pred-critical-001` | Critical excursion with spoilage and compressor-failure proxy labels. |
| Recovered shipment | `shp-pred-recovered-001` | Excursion followed by approved corrective action and recovery. |
| SLA-risk shipment | `shp-pred-sla-risk-001` | Thermal state mostly safe but timing/dwell pressure creates SLA risk. |
| Telemetry-loss shipment | `shp-pred-telemetry-loss-001` | Missing telemetry and low battery create visibility risk. |

All customers, carriers, facilities, warehouses, lanes, devices, containers, and incidents are fictional.

## Fixture Files

| File | Phase 3B Alignment |
| --- | --- |
| `README.md` | Fixture purpose, schema overview, labels, leakage boundaries, and future use. |
| `telemetry_feature_windows.csv` | Historical telemetry feature windows with window timestamps, derived features, quality fields, and synthetic provenance. |
| `risk_transitions.csv` | Risk transition facts with rule/explanation fields. |
| `alerts.csv` | Alert lifecycle facts, including open/resolved states. |
| `decisions.csv` | Decision facts with optional shipment/customer/incident/replay linkage. |
| `approvals.csv` | Human approval state and execution outcome where applicable. |
| `incidents.csv` | Incident outcome anchors and business-impact proxies. |
| `replay_runs.csv` | Replay linkage for each synthetic scenario. |
| `domain_context_linkage.csv` | Shipment/customer/SLA/lane/facility/warehouse/carrier context. |
| `labels.csv` | Prediction labels for Phase 3A targets. |

## Label Coverage

The label file includes examples for:

- temperature excursion probability
- SLA breach probability
- spoilage risk
- telemetry loss probability
- compressor failure probability

Compressor failure is represented only where the synthetic critical scenario includes refrigeration-underperformance evidence. It is not a production maintenance label and does not imply a trained compressor model exists.

## Data Contract Rules

The fixtures follow Phase 3B principles:

- `asOfTimestamp` identifies the prediction-time boundary for telemetry features.
- label rows occur after the prediction horizon starts.
- labels are stored separately from feature rows.
- rows include `dataOrigin=SIMULATED`.
- rows preserve `fixtureBacked=true`.
- rows preserve `productionData=false`.
- domain context includes source/version metadata.
- replay rows are clearly synthetic and dry-run oriented.

## Leakage-Prevention Boundaries

Future model or dataset-builder work must not:

- use labels as input features
- use post-horizon outcomes as prediction-time features
- use alert resolution before the resolution timestamp
- use approval execution outcome before approval/execution occurs
- mix these synthetic rows with production observations without explicit `dataOrigin`
- claim these rows demonstrate production predictive accuracy
- treat fixture-backed domain context as verified enterprise data

The telemetry-loss shipment includes a censored temperature-excursion label to demonstrate that weak observability should be represented explicitly rather than silently treated as a negative outcome.

## Future Model Use

These fixtures may support future phases by enabling:

- parser tests for Phase 3B schemas
- leakage-check tests
- feature-window validation
- dataset-builder dry runs
- prediction UI mock states
- model-card and explanation examples
- replay-linked prediction regression planning

They must not be used to claim:

- real customer performance
- real Miami-Dade integration
- production prediction quality
- validated model calibration
- operational throughput or reliability

## Acceptance Boundary

Phase 3C is complete when the synthetic datasets exist, are aligned with the Phase 3B contract, and clearly state that they are fictional reference fixtures only.
