# RUL Training

This directory is outside the runtime service image. It documents how commodity-specific RUL models are produced and promoted.

## Flow

1. Build training rows from feature vectors plus observed remaining shelf-life outcomes.
2. Train one model per commodity class.
3. Export the champion candidate to ONNX.
4. Log metrics, parameters, and artifacts to MLflow.
5. Promote only if the challenger beats champion on holdout error and calibration of uncertainty bands.

This implements the FR-RUL-08 champion/challenger gate. Production automation is intentionally separate from the serving path.
