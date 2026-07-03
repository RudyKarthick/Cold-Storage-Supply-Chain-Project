# V3 Phase 3G Runtime Prediction Scaffold

Phase 3G adds a disabled-by-default runtime scaffold in `rul-service` for reading V3 baseline prediction artifact metadata and exposing health/status only.

This does not change existing decision, risk, RUL, telemetry, agent, or guardrail behavior. It does not add databases, modify Docker, expose prediction inference, or wire prediction artifacts into runtime decisions.

## Configuration

Default behavior:

```bash
V3_PREDICTION_ENABLE=false
```

Optional local scaffold mode:

```bash
V3_PREDICTION_ENABLE=true
V3_PREDICTION_ARTIFACT_PATH=/tmp/v3-prediction-baseline
```

The RUL service also accepts `RUL_V3_PREDICTION_ENABLE` and `RUL_V3_PREDICTION_ARTIFACT_PATH` for environments that prefer the existing service prefix. The unprefixed `V3_...` variables are the documented V3 contract.

## Endpoint

```http
GET /v3/predictions/health
```

The endpoint reports:

- whether the V3 prediction scaffold is enabled,
- whether an artifact path is configured,
- whether the artifact directory exists,
- whether the baseline artifacts loaded successfully,
- synthetic/non-production metadata,
- available prediction targets,
- fallback/inactive reason,
- whether inference is available.

`inferenceAvailable` was `false` in Phase 3G. Phase 3I later adds a separate disabled-by-default
synthetic baseline inference endpoint that can become available only when valid artifacts are loaded.

## Loaded Artifacts

When enabled, the scaffold reads validated Phase 3E/3F artifact files from the configured local directory:

- `metrics.json`
- `baseline_model.json`
- `feature_summary.json`

Artifacts must include:

- `artifactSchemaVersion=v3-prediction-baseline-artifact-1`
- `artifactVersion`
- `fixtureBacked=true`
- `productionData=false`
- `modelType=baseline`
- `trainingData=synthetic`
- `runtimeServing=false`

The scaffold does not expose internal filesystem paths in the health response.

## Failure Behavior

If the scaffold is disabled, the health endpoint reports:

- `enabled=false`
- `artifact.loaded=false`
- `fallback.reason=v3_prediction_disabled`

If enabled but the artifact path is missing or invalid, it reports an inactive/fallback state instead of failing startup.

Examples:

- `v3_prediction_artifact_path_not_configured`
- `v3_prediction_artifact_path_missing`
- `v3_prediction_artifacts_invalid`

## Safety Boundary

Phase 3G does not:

- add prediction inference in Phase 3G,
- modify `/predict`,
- influence risk thresholds,
- influence agent decisions,
- affect HITL/guardrails,
- load artifacts into model serving,
- create a database,
- create a model registry,
- change Docker configuration.

Existing deterministic V2 behavior remains the active operational path.

## Tests

Relevant checks:

```bash
cd rul-service && ./.venv/bin/python -m pytest -q
./scripts/test-fast.sh
```

Tests cover disabled state, valid artifact metadata loading, missing path fallback, invalid artifact fallback, and exact `V3_PREDICTION_*` environment-variable mapping.
