# RUL Service

`rul-service` is the only Python service in Cold Chain Optimizer. It predicts Remaining Useful Life per perishable batch from cumulative thermal history emitted by `feature-service` on `reefer.features`.

It returns a point estimate, lower and upper uncertainty bounds, confidence, model version, a replayable feature snapshot, and a deterministic explanation for audit.

## Design

- Domain logic is independent from trained model artifacts through `ModelPort`.
- Tests use a deterministic `StubModel`; no `.onnx` file is required.
- ONNX Runtime is used only by the serving adapter.
- MLflow lookup is isolated in the model registry adapter.
- Irreversibility is enforced in the serving layer so RUL never recovers after damaging history.
- Cold start and unknown commodities fall back to conservative rule estimates with low confidence.
- Explanations describe the existing deterministic logic: thermal dose, excursion count, door events,
  humidity deviation, confidence source, and fallback source. They are not SHAP values or learned
  feature attribution.
- `training/` contains the first local training scaffold with a data contract, synthetic fixture,
  baseline trainer, metrics output, optional MLflow logging, and artifact-output tests. These
  artifacts are not wired into runtime inference yet.
- Runtime can optionally load local baseline training artifacts behind `RUL_ENABLE_MODEL_LOADING`.
  The flag defaults to `false`; with the flag disabled, behavior remains the deterministic runtime
  fallback.
- `training/promote_model.py` maintains local champion/challenger metadata only. Promotion does not
  alter runtime model selection or deploy artifacts.

## Run Checks

```bash
poetry install
poetry run pytest -v
poetry run ruff check .
poetry run mypy src/
```

If `uv` is installed, the equivalent commands are:

```bash
uv run pytest -v
uv run ruff check .
uv run mypy src/
```

## Endpoints

- `GET /health`
- `GET /ready`
- `GET /model/health`
- `GET /v3/predictions/health`
- `POST /v3/predictions/infer`
- `POST /predict`

## Optional Local Model Loading

Default runtime behavior:

```bash
RUL_ENABLE_MODEL_LOADING=false
```

Experimental local artifact loading:

```bash
RUL_ENABLE_MODEL_LOADING=true
RUL_MODEL_ARTIFACT_PATH=/path/to/training/outputs
RUL_MODEL_REGISTRY_METADATA_PATH=/path/to/training/model_registry.json
```

When enabled, the service looks for `<commodity>_baseline_model.json` artifacts produced by
`training/train.py`. If an artifact is missing or invalid, the service logs a fallback reason and
uses the deterministic runtime fallback. Internal artifact paths are not logged.

`GET /model/health` is read-only and reports whether model loading is enabled, whether the artifact
path is configured and exists without exposing the path, loaded commodities, failed commodity loads,
deterministic fallback status, artifact/model versions, and optional local registry metadata summary.

## V3 Prediction Scaffold

The V3 prediction runtime scaffold is disabled by default:

```bash
V3_PREDICTION_ENABLE=false
```

Optional local V3 artifact loading:

```bash
V3_PREDICTION_ENABLE=true
V3_PREDICTION_ARTIFACT_PATH=/tmp/v3-prediction-baseline
```

When enabled, `GET /v3/predictions/health` reads the Phase 3E/3F baseline artifact metadata
from `metrics.json`, `baseline_model.json`, and `feature_summary.json`. It reports whether artifacts
loaded, synthetic/non-production metadata, available prediction targets, and fallback/inactive
reasons.

`POST /v3/predictions/infer` works only when V3 prediction is enabled and valid baseline artifacts
are loaded. It returns synthetic baseline reference scores with deterministic rule-based explanation
metadata for each target. The explanations are operator-review context only; they are not SHAP,
learned attribution, or production ML explainability. This endpoint does not affect `/predict`, RUL
fallback, risk, agent, or decision behavior.

## Current Limitations

- The default runtime model is a deterministic fallback until MLflow/ONNX artifacts are configured.
- Kafka consumer/producer adapters are implemented but not exercised by the unit test suite.
- Champion/challenger promotion is documented in `training/README.md`; production automation is still TODO.
- RUL explanations can reference only fields present in the feature vector. Exact ontology thermal
  tolerance values are computed upstream by `feature-service` and are not yet carried as first-class
  RUL input fields.
- The training scaffold uses synthetic fixture data and local JSON artifacts only. It is not a
  production-ready RUL model and does not replace deterministic fallback behavior.
- MLflow logging in `training/train.py` is opt-in via `--mlflow`; runtime serving does not load
  registry artifacts yet.
- Optional local model loading supports only the JSON baseline scaffold artifacts. It does not load
  MLflow registry models, does not export/use ONNX, and is disabled by default.
- Local promotion metadata in `training/model_registry.json` is advisory. Runtime continues to load
  only the configured artifact directory and does not automatically follow champion metadata.
- `/model/health` intentionally avoids exposing internal filesystem paths.
- `/v3/predictions/infer` is synthetic reference inference only. It is not production ML and is not
  wired into decision automation. Its explanations describe deterministic baseline/reference logic
  and submitted feature evidence only.
