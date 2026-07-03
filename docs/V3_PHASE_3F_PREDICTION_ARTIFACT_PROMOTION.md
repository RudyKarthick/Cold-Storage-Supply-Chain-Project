# V3 Phase 3F Prediction Artifact Validation and Promotion Metadata

Phase 3F adds local validation and promotion metadata tooling for the offline baseline prediction artifacts produced by Phase 3E.

This remains an offline engineering scaffold. It does not change runtime prediction behavior, expose APIs, add databases, modify Docker, or wire artifacts into services.

## Purpose

Phase 3E can produce `metrics.json`, `baseline_model.json`, and `feature_summary.json`. Phase 3F makes those artifacts safer to handle by adding:

- artifact schema validation,
- explicit synthetic/non-production metadata checks,
- local champion/challenger registry metadata,
- promotion history,
- rollback metadata.

The registry is a JSON metadata file only. It is not a model registry, deployment system, or serving configuration.

## Artifact Validation

Validation is performed with:

```bash
python3 scripts/validate_v3_prediction_artifacts.py \
  --artifact-dir /tmp/v3-prediction-baseline
```

The validator checks:

- `metrics.json`, `baseline_model.json`, and `feature_summary.json` exist,
- each artifact includes `metadata`,
- each artifact has `artifactSchemaVersion` and `artifactVersion`,
- `fixtureBacked=true`,
- `productionData=false`,
- `modelType=baseline`,
- `trainingData=synthetic`,
- `runtimeServing=false`,
- all required prediction targets exist,
- probabilities and metrics are numeric and in valid ranges,
- feature summaries include expected numeric fields,
- the artifact version is consistent across the artifact set.

## Promotion Metadata

Promotion metadata is maintained with:

```bash
python3 scripts/promote_v3_prediction_baseline.py validate \
  --artifact-dir /tmp/v3-prediction-baseline

python3 scripts/promote_v3_prediction_baseline.py promote \
  --registry /tmp/v3-prediction-registry.json \
  --artifact-dir /tmp/v3-prediction-baseline \
  --operator local
```

Rollback is supported with:

```bash
python3 scripts/promote_v3_prediction_baseline.py rollback \
  --registry /tmp/v3-prediction-registry.json \
  --operator local
```

The registry tracks:

- registry schema version,
- current champion,
- challengers,
- promotion history,
- operator,
- timestamp,
- artifact path/reference,
- artifact version,
- synthetic/non-production warning.

## Registry Boundary

The local registry does not:

- deploy artifacts,
- serve predictions,
- change runtime model selection,
- affect RUL, risk, agent, telemetry, BFF, or console behavior,
- replace deterministic fallback,
- make production ML claims.

Every registry entry is marked as:

```json
{
  "fixtureBacked": true,
  "productionData": false,
  "modelType": "baseline",
  "trainingData": "synthetic",
  "runtimeServing": false
}
```

## Tests

```bash
python3 -m unittest \
  scripts/test_v3_prediction_artifact_validation.py \
  scripts/test_v3_prediction_promotion.py
```

The tests cover valid artifact sets, missing artifacts, invalid metadata, missing targets, metric range validation, promotion, challenger tracking, rollback, and rejection of invalid artifacts.

## Future Use

Future phases may use this metadata pattern before introducing a real model registry or runtime prediction service. Any runtime integration must add explicit feature flags, degraded-mode behavior, model cards, calibration evidence, and production-data validation before artifacts influence operator workflows.
