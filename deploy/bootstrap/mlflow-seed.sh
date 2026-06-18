#!/usr/bin/env bash
set -euo pipefail

MLFLOW_TRACKING_URI="${MLFLOW_TRACKING_URI:-http://mlflow:5000}"

echo "Waiting for MLflow at ${MLFLOW_TRACKING_URI}..."
until python - <<'PY'
import os, urllib.request
url = os.environ["MLFLOW_TRACKING_URI"] + "/health"
urllib.request.urlopen(url, timeout=2).read()
PY
do
  sleep 2
done

echo "MLflow is reachable. Local rul-service currently uses its conservative runtime baseline model."
echo "TODO: register a real champion model artifact when the RUL training pipeline is promoted."
