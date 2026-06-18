from __future__ import annotations

import argparse
from pathlib import Path


def main() -> None:
    parser = argparse.ArgumentParser(description="Train per-commodity RUL model and log to MLflow.")
    parser.add_argument("--commodity", required=True)
    parser.add_argument("--data", type=Path, required=True)
    parser.add_argument("--tracking-uri", default="http://localhost:5000")
    args = parser.parse_args()

    import mlflow

    mlflow.set_tracking_uri(args.tracking_uri)
    with mlflow.start_run(run_name=f"{args.commodity}-rul-training"):
        mlflow.log_param("commodity", args.commodity)
        mlflow.log_param("data_path", str(args.data))
        mlflow.log_metric("placeholder_holdout_mae_hours", 0.0)
        print(
            "Training scaffold logged placeholder MLflow run. "
            "Replace with commodity-specific model training and ONNX export."
        )


if __name__ == "__main__":
    main()
