# V3 Phase 3H Feature Engineering Pipeline

Phase 3H adds a reusable deterministic feature engineering layer inside `rul-service` for future prediction models.

This phase does not implement prediction inference, expose APIs, change `/predict`, alter runtime decision behavior, add databases, or modify Docker. The feature engineering module is internal and test-covered only.

## Purpose

Future predictive intelligence needs repeatable features that can be computed consistently across training, validation, replay, and eventual runtime serving. Phase 3H creates the first reusable feature calculators without wiring them into serving.

## Module

Implementation:

```text
rul-service/src/rul_service/domain/v3_feature_engineering.py
```

Tests:

```text
rul-service/tests/unit/test_v3_feature_engineering.py
```

## Feature Groups

### Temperature

Calculated features:

- rolling mean
- rolling max
- rolling min
- slope per hour
- deviation from setpoint

### Humidity

Calculated features:

- rolling mean
- trend per hour

### Battery

Calculated features:

- discharge trend per hour

### Telemetry

Calculated features:

- packet frequency per hour
- missing interval count
- duplicate sequence count

### Alerts

Calculated features:

- alerts in the last hour
- alerts in the last day

### Shipment

Calculated features:

- SLA remaining hours
- customer priority score
- commodity sensitivity score

### Decision

Calculated features:

- intervention count
- suppression count

## Feature Vector

`V3PredictionFeatureVector` wraps computed features as an immutable mapping and validates feature names before use.

The vector is not passed to `/predict`, not exposed through any API, and not loaded by the Phase 3G health scaffold.

## Leakage Guard

The feature vector rejects leakage-like feature names containing terms such as:

- `label`
- `actual`
- `outcome`
- `resolved`
- `closed`
- `spoiled`
- `breached`
- `failed`

This is a first guardrail against accidentally using outcome or post-event fields as model inputs.

## Determinism

All calculators are deterministic:

- no random sampling,
- no external service calls,
- no time-dependent defaults,
- no database reads,
- no runtime side effects.

Inputs must be provided explicitly by callers.

## Boundary

Phase 3H does not:

- add a prediction inference endpoint,
- wire features into runtime prediction,
- change RUL deterministic fallback,
- change risk evaluation,
- change agent decisions,
- change telemetry schemas,
- write feature rows to storage,
- alter Docker or deployment behavior.

## Validation

Relevant commands:

```bash
cd rul-service
./.venv/bin/python -m pytest -q

cd ..
./scripts/test-fast.sh
```

Tests cover every calculator group, leakage validation, and deterministic assembly into a feature vector.

## Future Use

Future Phase 3 work may connect this module to:

- offline dataset builders,
- replay-based prediction regression tests,
- model training pipelines,
- prediction explainability,
- runtime prediction serving behind explicit feature flags.

Those integrations remain deferred and must preserve deterministic fallback and human-in-the-loop boundaries.
