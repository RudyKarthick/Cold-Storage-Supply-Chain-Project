# V3 Synthetic Prediction Fixtures

Status: fictional Phase 3C reference data only.

These CSV files provide small synthetic datasets aligned with `docs/V3_PHASE_3B_HISTORICAL_PREDICTION_DATA_CONTRACT.md`. They are intended for future contract validation, dataset-builder tests, replay/model-regression planning, and demo explanation work.

They are not production observations, not real customer data, not real Miami-Dade operational records, and not evidence of model quality.

## Scenario Set

The fixtures cover six Miami-Dade reference scenarios:

- `shp-pred-normal-001`: normal shipment
- `shp-pred-warning-001`: warning shipment
- `shp-pred-critical-001`: critical shipment
- `shp-pred-recovered-001`: recovered shipment
- `shp-pred-sla-risk-001`: SLA-risk shipment
- `shp-pred-telemetry-loss-001`: telemetry-loss shipment

## Files

| File | Purpose |
| --- | --- |
| `telemetry_feature_windows.csv` | Windowed telemetry features before label horizons close. |
| `risk_transitions.csv` | Synthetic deterministic risk transitions. |
| `alerts.csv` | Alert lifecycle facts. |
| `decisions.csv` | Agent/operator decision facts. |
| `approvals.csv` | Human-in-the-loop approval facts. |
| `incidents.csv` | Incident outcome anchors. |
| `replay_runs.csv` | Synthetic replay linkage and scenario metadata. |
| `domain_context_linkage.csv` | Shipment/customer/SLA/lane/facility/carrier context fields. |
| `labels.csv` | Future prediction labels and outcomes. |

## Label Coverage

The label fixture includes:

- temperature excursion probability
- SLA breach probability
- spoilage risk
- telemetry loss probability
- compressor failure probability

`compressor_failure_probability` is included only as a synthetic supported example because telemetry and incident fields contain enough fictional evidence to represent refrigeration degradation. It is not a trained maintenance model.

## Leakage-Prevention Boundary

Rows use `asOfTimestamp` to show the prediction-time boundary. Labels are defined after the prediction horizon closes. Future implementation must not use:

- alert resolution fields before resolution time
- decision execution outcome before execution
- incident closure/root cause before closure
- actual label values as features
- synthetic/replay rows as production observations

All rows include or imply `dataOrigin=SIMULATED`, `fixtureBacked=true`, and `productionData=false`.

## Future Use

Future Phase 3 work may use these fixtures to:

- validate parsing against the Phase 3B contract
- test leakage checks
- prototype feature-window calculations
- test dataset-builder behavior
- test prediction UI and explanation display with known labels

Future work must not use these rows to claim production predictive accuracy.
