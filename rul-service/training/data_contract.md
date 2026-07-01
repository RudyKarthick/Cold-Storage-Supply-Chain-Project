# RUL Training Data Contract

Status: V2 training scaffold contract. This is not a production model contract yet.

The first real RUL training slice uses CSV rows built from feature windows plus observed remaining
useful life labels. The training script validates this contract and trains local baseline artifacts
only. Runtime inference is not wired to these artifacts.

## Required Columns

| Column | Type | Description |
| --- | --- | --- |
| `commodity` | string | Commodity class, normalized to lowercase for per-commodity training. |
| `window_start` | ISO-8601 timestamp | Start of the feature aggregation window. |
| `window_end` | ISO-8601 timestamp | End of the feature aggregation window. |
| `feature_timestamp` | ISO-8601 timestamp | Timestamp associated with the feature vector. |
| `rolling_temp_mean_c` | float | Rolling mean temperature in Celsius. |
| `rolling_temp_variance` | float >= 0 | Rolling temperature variance. |
| `time_above_limit_hours` | float >= 0 | Hours above the resolved safe temperature limit. |
| `excursion_count` | integer >= 0 | Count of temperature excursions in the window/history. |
| `excursion_magnitude_c` | float >= 0 | Cumulative excursion magnitude above the safe limit. |
| `humidity_deviation` | float | Humidity deviation from the target relative humidity. |
| `door_open_count` | integer >= 0 | Count of door-open events. |
| `time_in_transit_hours` | float >= 0 | Transit age at feature timestamp. |
| `remaining_useful_life_hours` | float >= 0 | Training label: observed remaining useful life in hours. |

## Optional Columns

| Column | Type | Description |
| --- | --- | --- |
| `censored` | boolean-like string | Marks labels that are right-censored or otherwise incomplete. |
| `quality_flag` | string | Data quality marker, such as `ok`, `estimated`, or `exclude_candidate`. |
| `source` | string | Dataset source, replay run, simulator run, or historical extract identifier. |

## Label Meaning

`remaining_useful_life_hours` is the observed hours remaining from `feature_timestamp` until the
batch reaches the agreed spoilage, excursion, delivery rejection, or quality-failure endpoint.
The endpoint definition must be consistent within a training dataset.

## Current Limits

- This contract does not define production censoring math yet.
- The fixture is synthetic and exists only to exercise the training pipeline.
- The scaffold writes local JSON artifacts. It does not register MLflow models or export ONNX.
- Runtime RUL prediction continues to use the existing deterministic/model-port behavior.
