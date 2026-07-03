# V3 Phase 3M: Prediction Analytics and Governance Report

## Purpose

Phase 3M adds a local prediction analytics and governance report generator for V3 baseline prediction artifacts. It turns Phase 3E/3F artifacts and Phase 3L evaluation outputs into a human-readable report that can be reviewed before any future production-serving work is considered.

This phase is local reporting only. It does not change runtime prediction behavior, risk evaluation, agent decisions, telemetry processing, Docker, persistence, or service APIs.

## What Was Added

- `scripts/generate_v3_prediction_governance_report.py`
  - reads validated baseline artifacts,
  - reads Phase 3L evaluation outputs,
  - optionally reads local promotion registry metadata,
  - generates a Markdown governance report,
  - optionally writes a JSON summary.
- `scripts/test_v3_prediction_governance_report.py`
  - validates successful report generation,
  - verifies missing registry handling,
  - verifies missing evaluation files fail clearly,
  - verifies synthetic/non-production warnings are preserved.
- `scripts/test-fast.sh`
  - now runs the governance report tests.

## Inputs

The report generator expects:

- baseline artifacts:
  - `metrics.json`,
  - `baseline_model.json`,
  - `feature_summary.json`;
- Phase 3L evaluation outputs:
  - `evaluation_report.json`,
  - `prediction_results.csv`,
  - `confusion_summary.json`;
- optional local promotion registry metadata from `scripts/promote_v3_prediction_baseline.py`.

Example:

```bash
python3 scripts/generate_v3_prediction_governance_report.py \
  --artifact-dir /tmp/v3-prediction-baseline \
  --evaluation-dir /tmp/v3-prediction-evaluation \
  --output-md /tmp/v3-prediction-governance-report.md
```

Optional JSON output:

```bash
python3 scripts/generate_v3_prediction_governance_report.py \
  --artifact-dir /tmp/v3-prediction-baseline \
  --evaluation-dir /tmp/v3-prediction-evaluation \
  --output-md /tmp/v3-prediction-governance-report.md \
  --output-json /tmp/v3-prediction-governance-report.json
```

## Report Contents

The generated report includes:

- model and artifact metadata,
- training data provenance,
- synthetic/non-production boundary,
- prediction targets,
- evaluation metrics,
- confusion summary,
- target coverage,
- known limitations,
- recommended next actions,
- promotion status and champion metadata when a registry is provided,
- an explicit not-production-ready statement.

## Safety Boundary

The report is intentionally conservative. It states that:

- artifacts are synthetic fixture-backed references,
- data is not production customer data,
- evaluation results are local no-Docker evidence only,
- baseline predictors are not production ML models,
- promotion metadata does not deploy or serve artifacts.

## Failure Behavior

The generator fails clearly when required evaluation files are missing or artifacts fail validation. Missing promotion registry metadata is handled as a reportable state, not as a failure, because registry metadata is optional for this phase.

## Known Limitations

- The report summarizes synthetic fixture quality, not real-world prediction performance.
- The current baseline uses observed label rates and does not represent calibrated production ML.
- The report does not include model drift, data drift, fairness, or live operational monitoring.
- The promotion registry is local JSON metadata only.
- No runtime service consumes the generated report.

## Future Use

Future phases can build on this report by adding:

- model-card templates,
- champion/challenger comparison tables,
- calibration metrics,
- drift checks,
- replay scenario coverage summaries,
- production release gates after verified real operational data exists.
