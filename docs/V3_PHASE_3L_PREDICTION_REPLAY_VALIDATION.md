# V3 Phase 3L: Prediction Replay Validation

## Purpose

Phase 3L adds no-Docker offline validation for V3 baseline prediction artifacts. It compares synthetic fixture labels against predictions produced from the local baseline artifact rates and writes repeatable evaluation outputs.

This is replay-style validation, not runtime prediction serving. It does not change risk evaluation, agent decisions, RUL behavior, telemetry schemas, Docker configuration, or any production path.

## What Was Added

- `scripts/evaluate_v3_prediction_baseline.py`
  - validates V3 prediction fixtures,
  - validates V3 baseline artifacts,
  - computes baseline predictions for fixture labels,
  - compares predictions against synthetic labels,
  - writes evaluation artifacts to a caller-provided output directory.
- `scripts/test_v3_prediction_replay_validation.py`
  - covers successful evaluation,
  - missing artifacts,
  - missing labels,
  - metrics generation,
  - synthetic/non-production metadata.
- `scripts/test-fast.sh`
  - now includes the replay validation tests.

## Inputs

The evaluator expects:

- validated synthetic prediction fixtures under `docs/fixtures/v3/prediction/`,
- local baseline artifacts from Phase 3E/3F:
  - `metrics.json`,
  - `baseline_model.json`,
  - `feature_summary.json`.

Example:

```bash
python3 scripts/train_v3_prediction_baseline.py \
  --input-dir docs/fixtures/v3/prediction \
  --output-dir /tmp/v3-prediction-baseline

python3 scripts/evaluate_v3_prediction_baseline.py \
  --fixture-dir docs/fixtures/v3/prediction \
  --artifact-dir /tmp/v3-prediction-baseline \
  --output-dir /tmp/v3-prediction-evaluation
```

## Outputs

The evaluator writes:

- `evaluation_report.json`
  - metadata,
  - overall accuracy, precision, recall, false positives, false negatives, target coverage, confidence summary,
  - per-target metrics,
  - unsupported synthetic labels if present.
- `prediction_results.csv`
  - row-level synthetic label versus predicted label comparisons.
- `confusion_summary.json`
  - per-target and overall true positive, false positive, true negative, false negative counts.

All outputs preserve:

- `fixtureBacked=true`,
- `productionData=false`,
- `trainingData=synthetic`,
- `evaluationType=offline_replay_validation`,
- `runtimeServing=false`.

## Metrics

The evaluator reports, where applicable:

- accuracy,
- precision,
- recall,
- false positives,
- false negatives,
- target coverage,
- confidence min/max/mean.

The current baseline uses observed positive-label rates from synthetic fixtures. The prediction threshold remains `0.5`, matching the baseline artifact contract.

## Boundaries

Phase 3L does not:

- expose a runtime API,
- enable predictions by default,
- integrate predictions into risk or agent decisions,
- add a database,
- add Docker requirements,
- claim production ML quality,
- replace deterministic V2 behavior.

## Failure Behavior

The evaluator fails clearly before writing outputs when:

- fixture validation fails,
- `labels.csv` is missing,
- artifact validation fails,
- required artifact files are missing or invalid.

This keeps replay validation deterministic and prevents ambiguous evaluation evidence.

## Future Use

Future Phase 3 work can build on this by:

- evaluating richer model artifacts,
- adding calibration reports,
- comparing champion and challenger artifacts,
- replaying simulator-generated scenarios into prediction datasets,
- adding model-card release gates.

Those future steps must continue to preserve deterministic fallback and avoid production claims until verified with real operational data.
