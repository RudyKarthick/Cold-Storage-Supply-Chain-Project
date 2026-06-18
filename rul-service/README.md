# RUL Service

`rul-service` is the only Python service in Cold Chain Optimizer. It predicts Remaining Useful Life per perishable batch from cumulative thermal history emitted by `feature-service` on `reefer.features`.

It returns a point estimate, lower and upper uncertainty bounds, confidence, model version, and a replayable feature snapshot for audit.

## Design

- Domain logic is independent from trained model artifacts through `ModelPort`.
- Tests use a deterministic `StubModel`; no `.onnx` file is required.
- ONNX Runtime is used only by the serving adapter.
- MLflow lookup is isolated in the model registry adapter.
- Irreversibility is enforced in the serving layer so RUL never recovers after damaging history.
- Cold start and unknown commodities fall back to conservative rule estimates with low confidence.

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
- `POST /predict`

## Current Limitations

- The default runtime model is a deterministic fallback until MLflow/ONNX artifacts are configured.
- Kafka consumer/producer adapters are implemented but not exercised by the unit test suite.
- Champion/challenger promotion is documented in `training/README.md`; production automation is still TODO.
