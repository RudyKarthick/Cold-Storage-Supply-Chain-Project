# V3 Phase 3I Prediction Inference API

Phase 3I adds a disabled-by-default V3 prediction inference endpoint in `rul-service`.

This endpoint is separate from the existing RUL `/predict` endpoint. It does not change RUL behavior, risk evaluation, agent decisions, telemetry processing, guardrails, or Docker configuration. It does not add a database.

## Endpoint

```http
POST /v3/predictions/infer
```

The endpoint works only when:

```bash
V3_PREDICTION_ENABLE=true
V3_PREDICTION_ARTIFACT_PATH=/path/to/validated/baseline/artifacts
```

If the scaffold is disabled, missing, or invalid, the endpoint returns a safe inactive response instead of an internal stack trace.

## Input

The request accepts a simple feature payload aligned with the Phase 3H feature vector:

```json
{
  "features": {
    "temperature_rolling_mean_c": 5.5,
    "telemetry_missing_interval_count": 1,
    "shipment_sla_remaining_hours": 12
  },
  "time_horizon_hours": 24
}
```

`features` must be a JSON object with numeric values. Missing optional features are allowed because the first baseline model uses artifact-level observed rates rather than advanced feature-dependent ML.

## Output

When active, the response includes:

- prediction targets,
- prediction scores,
- confidence,
- time horizon,
- model/artifact metadata,
- `fixtureBacked=true`,
- `productionData=false`,
- `runtimeServing=true`,
- synthetic/non-production warning,
- supporting evidence from the baseline artifact.

Example shape:

```json
{
  "active": true,
  "enabled": true,
  "predictionTargets": {
    "temperature_excursion_probability": {
      "predictionScore": 0.5,
      "confidence": 0.6,
      "timeHorizonHours": 24,
      "recommendedAction": "review_with_operator"
    }
  },
  "fixtureBacked": true,
  "productionData": false,
  "runtimeServing": true,
  "warning": "Baseline synthetic reference inference only. Not production ML and not wired into decisions."
}
```

## Baseline Logic

Phase 3I uses the Phase 3E/3F baseline artifact rates from `baseline_model.json`.

The endpoint does not implement advanced ML. Input features are accepted to establish the future request contract and to validate leakage boundaries, but the first baseline scores come from observed synthetic label rates.

## Validation

The endpoint:

- rejects leakage-like feature names such as outcome, label, actual, resolved, closed, spoiled, breached, or failed fields,
- rejects invalid payload shapes using FastAPI/Pydantic validation,
- handles missing optional features gracefully,
- returns inactive/fallback responses for disabled or invalid artifact states.

## Safety Boundary

Phase 3I does not:

- change `/predict`,
- change deterministic RUL fallback,
- change risk evaluation,
- change agent decisions,
- wire predictions into recommendations,
- write prediction results to storage,
- add a database,
- modify Docker.

The endpoint is synthetic reference inference only. It is not production ML and not decision automation.

## Validation Commands

```bash
cd rul-service
./.venv/bin/python -m pytest -q

cd ..
./scripts/test-fast.sh
```
