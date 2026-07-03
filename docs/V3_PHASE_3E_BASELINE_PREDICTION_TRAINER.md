# V3 Phase 3E Baseline Prediction Trainer

Phase 3E adds an offline baseline trainer for the synthetic V3 prediction fixtures. It is a local engineering scaffold only. It does not change runtime prediction behavior, expose APIs, add databases, add Docker requirements, or wire predictions into any service.

## Purpose

The trainer proves that the Phase 3B data contract and Phase 3C fixtures can support repeatable prediction artifact generation after Phase 3D validation. It creates simple baseline artifacts that future prediction-engine work can compare against.

This is not a production ML model. It computes deterministic observed-label-rate baselines from fictional fixture data.

## Command

```bash
python3 scripts/train_v3_prediction_baseline.py \
  --input-dir docs/fixtures/v3/prediction \
  --output-dir /tmp/v3-prediction-baseline
```

The trainer validates fixtures first by reusing `scripts/validate_v3_prediction_fixtures.py`. If validation fails, training stops before writing artifacts.

## Prediction Targets

The first baseline targets are:

- `temperature_excursion_probability`
- `sla_breach_probability`
- `spoilage_risk`
- `telemetry_loss_probability`

`compressor_failure_probability` remains fixture-validated for future maintenance prediction work, but it is not included in this first trainer slice.

## Artifact Outputs

The output directory contains:

- `metrics.json`: per-target row counts, positive/negative counts, censored-row exclusions, baseline positive rate, and baseline accuracy.
- `baseline_model.json`: per-target baseline probabilities and prediction rule metadata.
- `feature_summary.json`: numeric feature summaries and per-target positive/negative feature means.

Every artifact includes:

```json
{
  "artifactSchemaVersion": "v3-prediction-baseline-artifact-1",
  "artifactVersion": "baseline-...",
  "fixtureBacked": true,
  "productionData": false,
  "modelType": "baseline",
  "trainingData": "synthetic",
  "runtimeServing": false
}
```

## Baseline Logic

For each target, the trainer:

1. Loads `telemetry_feature_windows.csv` and `labels.csv`.
2. Excludes censored labels from baseline computation.
3. Computes the observed positive-label rate.
4. Uses a simple `>= 0.5` threshold only for offline metric reporting.
5. Writes local JSON artifacts.

No ML library is required.

## Safety Boundary

Phase 3E does not:

- serve predictions,
- modify deterministic RUL or risk behavior,
- affect agent decisions,
- expose prediction APIs,
- add persistence,
- add a feature store,
- introduce production model claims.

Future phases must treat these artifacts as baseline evidence only.

## Tests

```bash
python3 -m unittest scripts/test_v3_prediction_baseline.py
```

The tests cover successful training, metadata, missing fixture failure, invalid fixture failure, and artifact feature summaries.

## Future Use

Future Phase 3 work may use this scaffold to compare trained models against a transparent baseline. Any future production-grade prediction work must add explicit model evaluation, drift monitoring, model cards, runtime feature flags, and degraded-mode behavior before service integration.
