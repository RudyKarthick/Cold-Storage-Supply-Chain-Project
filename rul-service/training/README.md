# RUL Training

This directory is outside the runtime serving path. It contains the first V2 scaffold for producing
commodity-specific RUL training artifacts from feature windows plus observed remaining useful life
labels.

This scaffold does not replace runtime inference and does not export ONNX artifacts yet. MLflow
logging is optional and only records the local scaffold metrics/artifacts when explicitly requested.

## Current Slice

- `data_contract.md`: expected training row schema.
- `fixtures/synthetic_rul_training.csv`: tiny synthetic fixture for local smoke tests.
- `train.py`: local baseline trainer that validates CSV columns, trains one simple linear baseline
  per commodity, writes JSON artifacts, and emits metrics.
- `promote_model.py`: local champion/challenger metadata utility. It validates artifacts, promotes a
  challenger in a JSON registry, and can roll back to the previous champion. It does not deploy or
  change runtime selection.

## Model Naming

The scaffold uses this model naming convention:

```text
cold-chain-rul-<commodity>
```

Examples:

- `cold-chain-rul-salmon`
- `cold-chain-rul-mango`

These names are logged as MLflow parameters only. They are not registered as serving models in this
slice.

## Run

From `rul-service`:

```bash
./.venv/bin/python training/train.py \
  --data training/fixtures/synthetic_rul_training.csv \
  --output-dir training/outputs
```

Expected outputs:

- `training/outputs/metrics.json`
- `training/outputs/<commodity>_baseline_model.json`

Each model artifact includes:

- `model_version`
- `commodity`
- `training_timestamp`
- `data_contract_version`
- `training_metrics`
- `artifact_version`

These artifacts are training proof only. They are not loaded by `rul-service` runtime inference.
They can be used by the experimental local runtime loader only when `RUL_ENABLE_MODEL_LOADING=true`
and `RUL_MODEL_ARTIFACT_PATH` points at the output directory.

Optionally log the local outputs to MLflow:

```bash
./.venv/bin/python training/train.py \
  --data training/fixtures/synthetic_rul_training.csv \
  --output-dir training/outputs \
  --mlflow \
  --tracking-uri sqlite:////tmp/cco-rul-mlflow.db \
  --experiment-name cold-chain-rul-training
```

When `--mlflow` is omitted, the script does not import or require MLflow. When `--mlflow` is used,
the script logs:

- training parameters,
- data contract version `rul-training/v1`,
- per-commodity MAE and baseline MAE metrics,
- local model JSON artifacts,
- aggregate `metrics.json`.

## Target Flow

1. Build training rows from feature vectors plus observed remaining shelf-life outcomes.
2. Train one model per commodity class.
3. Export the champion candidate to ONNX.
4. Register and promote candidate artifacts through MLflow.
5. Promote only if the challenger beats champion on holdout error and calibration of uncertainty bands.

The final flow will implement the FR-RUL-08 champion/challenger gate. Production automation and
runtime serving integration remain separate from this scaffold.

## Local Promotion Registry

Promotion metadata is stored separately from runtime artifacts. The local registry is JSON:

```json
{
  "schema_version": "rul-local-model-registry/v1",
  "commodities": {
    "salmon": {
      "current_champion": {},
      "available_challengers": [],
      "promotion_history": []
    }
  }
}
```

Validate an artifact:

```bash
./.venv/bin/python training/promote_model.py validate \
  --artifact training/outputs/salmon_baseline_model.json
```

Promote a challenger in local metadata:

```bash
./.venv/bin/python training/promote_model.py promote \
  --registry training/model_registry.json \
  --artifact training/outputs/salmon_baseline_model.json \
  --operator local
```

Roll back to the previous champion:

```bash
./.venv/bin/python training/promote_model.py rollback \
  --registry training/model_registry.json \
  --commodity salmon \
  --operator local
```

Promotion only updates `training/model_registry.json`. It does not copy artifacts, update
`RUL_MODEL_ARTIFACT_PATH`, enable model loading, register MLflow models, or deploy anything.

## Runtime Loader Compatibility

`training/train.py` writes JSON artifacts named:

```text
<commodity>_baseline_model.json
```

The runtime loader can read those files when explicitly enabled:

```bash
RUL_ENABLE_MODEL_LOADING=true
RUL_MODEL_ARTIFACT_PATH=training/outputs
RUL_MODEL_REGISTRY_METADATA_PATH=training/model_registry.json
```

This is a local scaffold path only. Missing, mismatched, or corrupted artifacts fall back to the
deterministic runtime model. Registry loading and production promotion remain future work.
`RUL_MODEL_REGISTRY_METADATA_PATH` is optional and only lets `/model/health` report a sanitized
summary of champion/challenger metadata.

Read model status without exposing local paths:

```bash
curl http://localhost:8000/model/health
```

## Tests

```bash
./.venv/bin/python -m pytest -q tests/unit/test_training_pipeline.py
```

The tests cover dataset validation, missing required columns, baseline training, artifact output,
fake MLflow logging behavior, local artifact loading, corrupted artifacts, disabled feature flag, and
fallback routing. Promotion tests cover artifact metadata validation, promote, rollback, invalid
artifacts, and CLI validation. Model health tests cover disabled loading, valid artifact status,
missing artifact path, and invalid artifact fallback.
