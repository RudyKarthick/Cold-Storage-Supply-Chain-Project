from __future__ import annotations

import argparse
import csv
import json
from dataclasses import dataclass
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

import numpy as np


DATA_CONTRACT_VERSION = "rul-training/v1"
MODEL_ARTIFACT_VERSION = "baseline-json/v1"
MODEL_NAME_PREFIX = "cold-chain-rul"
REQUIRED_COLUMNS = (
    "commodity",
    "window_start",
    "window_end",
    "feature_timestamp",
    "rolling_temp_mean_c",
    "rolling_temp_variance",
    "time_above_limit_hours",
    "excursion_count",
    "excursion_magnitude_c",
    "humidity_deviation",
    "door_open_count",
    "time_in_transit_hours",
    "remaining_useful_life_hours",
)
OPTIONAL_COLUMNS = (
    "censored",
    "quality_flag",
    "source",
)
FEATURE_COLUMNS = (
    "rolling_temp_mean_c",
    "rolling_temp_variance",
    "time_above_limit_hours",
    "excursion_count",
    "excursion_magnitude_c",
    "humidity_deviation",
    "door_open_count",
    "time_in_transit_hours",
)
LABEL_COLUMN = "remaining_useful_life_hours"


class TrainingDataError(ValueError):
    pass


@dataclass(frozen=True)
class TrainingResult:
    commodity: str
    row_count: int
    mae_hours: float
    baseline_mae_hours: float
    artifact_path: Path
    model_name: str


def load_rows(path: Path) -> list[dict[str, str]]:
    with path.open("r", encoding="utf-8", newline="") as handle:
        reader = csv.DictReader(handle)
        if reader.fieldnames is None:
            raise TrainingDataError("training CSV must include a header row")
        validate_columns(reader.fieldnames)
        rows = list(reader)
    if not rows:
        raise TrainingDataError("training CSV must contain at least one row")
    return rows


def validate_columns(columns: list[str] | tuple[str, ...]) -> None:
    missing = [column for column in REQUIRED_COLUMNS if column not in columns]
    if missing:
        raise TrainingDataError(f"missing required training columns: {', '.join(missing)}")


def validate_numeric_rows(rows: list[dict[str, str]]) -> None:
    numeric_columns = FEATURE_COLUMNS + (LABEL_COLUMN,)
    for index, row in enumerate(rows, start=2):
        if not row.get("commodity", "").strip():
            raise TrainingDataError(f"row {index}: commodity is required")
        for column in numeric_columns:
            try:
                value = float(row[column])
            except ValueError as exc:
                raise TrainingDataError(f"row {index}: {column} must be numeric") from exc
            if column != "humidity_deviation" and value < 0:
                raise TrainingDataError(f"row {index}: {column} must be non-negative")


def train_all(rows: list[dict[str, str]], output_dir: Path) -> list[TrainingResult]:
    validate_numeric_rows(rows)
    output_dir.mkdir(parents=True, exist_ok=True)
    results = []
    for commodity in sorted({row["commodity"].strip().lower() for row in rows}):
        commodity_rows = [row for row in rows if row["commodity"].strip().lower() == commodity]
        results.append(train_commodity(commodity, commodity_rows, output_dir))

    metrics = {
        "training_mode": "local_baseline_scaffold",
        "data_contract_version": DATA_CONTRACT_VERSION,
        "runtime_inference_wired": False,
        "results": [
            {
                "commodity": result.commodity,
                "model_name": result.model_name,
                "row_count": result.row_count,
                "mae_hours": result.mae_hours,
                "baseline_mae_hours": result.baseline_mae_hours,
                "artifact_path": str(result.artifact_path),
            }
            for result in results
        ],
    }
    (output_dir / "metrics.json").write_text(json.dumps(metrics, indent=2) + "\n", encoding="utf-8")
    return results


def train_commodity(commodity: str, rows: list[dict[str, str]], output_dir: Path) -> TrainingResult:
    features = np.array([[float(row[column]) for column in FEATURE_COLUMNS] for row in rows], dtype=float)
    labels = np.array([float(row[LABEL_COLUMN]) for row in rows], dtype=float)
    design = np.column_stack([np.ones(len(features)), features])
    coefficients, *_ = np.linalg.lstsq(design, labels, rcond=None)
    predictions = np.maximum(0.0, design @ coefficients)
    mae = float(np.mean(np.abs(predictions - labels)))
    baseline = float(np.mean(labels))
    baseline_mae = float(np.mean(np.abs(baseline - labels)))
    model_name = model_name_for(commodity)
    model_version = f"{model_name}:{MODEL_ARTIFACT_VERSION}"
    training_timestamp = datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")
    artifact = {
        "artifact_type": "linear_baseline_scaffold",
        "artifact_version": MODEL_ARTIFACT_VERSION,
        "data_contract_version": DATA_CONTRACT_VERSION,
        "model_version": model_version,
        "model_name": model_name,
        "commodity": commodity,
        "training_timestamp": training_timestamp,
        "feature_columns": FEATURE_COLUMNS,
        "label_column": LABEL_COLUMN,
        "intercept": float(coefficients[0]),
        "coefficients": {
            column: float(value)
            for column, value in zip(FEATURE_COLUMNS, coefficients[1:], strict=True)
        },
        "row_count": len(rows),
        "mae_hours": mae,
        "baseline_mae_hours": baseline_mae,
        "training_metrics": {
            "mae_hours": mae,
            "baseline_mae_hours": baseline_mae,
            "row_count": len(rows),
        },
        "runtime_inference_wired": False,
        "production_ready": False,
    }
    artifact_path = output_dir / f"{commodity}_baseline_model.json"
    artifact_path.write_text(json.dumps(artifact, indent=2) + "\n", encoding="utf-8")
    return TrainingResult(
        commodity=commodity,
        row_count=len(rows),
        mae_hours=mae,
        baseline_mae_hours=baseline_mae,
        artifact_path=artifact_path,
        model_name=model_name,
    )


def train_from_csv(data_path: Path, output_dir: Path) -> list[TrainingResult]:
    rows = load_rows(data_path)
    return train_all(rows, output_dir)


def model_name_for(commodity: str) -> str:
    normalized = commodity.strip().lower().replace("_", "-")
    return f"{MODEL_NAME_PREFIX}-{normalized}"


def log_to_mlflow(results: list[TrainingResult],
                  data_path: Path,
                  output_dir: Path,
                  tracking_uri: str | None,
                  experiment_name: str) -> None:
    try:
        import mlflow  # type: ignore[import-not-found]
    except ImportError as exc:
        raise TrainingDataError("MLflow logging requested but mlflow is not installed") from exc

    try:
        if tracking_uri:
            mlflow.set_tracking_uri(tracking_uri)
        mlflow.set_experiment(experiment_name)
        with mlflow.start_run(run_name="rul-baseline-training-scaffold"):
            mlflow.log_param("training_mode", "local_baseline_scaffold")
            mlflow.log_param("data_contract_version", DATA_CONTRACT_VERSION)
            mlflow.log_param("data_path", str(data_path))
            mlflow.log_param("runtime_inference_wired", False)
            mlflow.log_param("production_ready", False)
            mlflow.log_param("feature_columns", ",".join(FEATURE_COLUMNS))
            mlflow.log_param("label_column", LABEL_COLUMN)
            for result in results:
                metric_prefix = result.commodity
                mlflow.log_param(f"{metric_prefix}_model_name", result.model_name)
                mlflow.log_param(f"{metric_prefix}_row_count", result.row_count)
                mlflow.log_metric(f"{metric_prefix}_mae_hours", result.mae_hours)
                mlflow.log_metric(f"{metric_prefix}_baseline_mae_hours", result.baseline_mae_hours)
                mlflow.log_artifact(str(result.artifact_path), artifact_path="models")
            metrics_path = output_dir / "metrics.json"
            if metrics_path.exists():
                mlflow.log_artifact(str(metrics_path), artifact_path="metrics")
    except Exception as exc:
        raise TrainingDataError(f"MLflow logging failed: {exc}") from exc


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Train local baseline RUL models from a CSV fixture.")
    parser.add_argument(
        "--data",
        type=Path,
        default=Path(__file__).resolve().parent / "fixtures" / "synthetic_rul_training.csv",
        help="Training CSV path. Defaults to the synthetic fixture.",
    )
    parser.add_argument(
        "--output-dir",
        type=Path,
        default=Path(__file__).resolve().parent / "outputs",
        help="Local artifact output directory.",
    )
    parser.add_argument("--mlflow", action="store_true", help="Optionally log local outputs to MLflow.")
    parser.add_argument("--tracking-uri", default=None, help="Optional MLflow tracking URI.")
    parser.add_argument(
        "--experiment-name",
        default="cold-chain-rul-training",
        help="MLflow experiment name when --mlflow is used.",
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    try:
        results = train_from_csv(args.data, args.output_dir)
        if args.mlflow:
            log_to_mlflow(results, args.data, args.output_dir, args.tracking_uri, args.experiment_name)
    except TrainingDataError as exc:
        print(f"ERROR {exc}")
        return 2

    print(json.dumps({"results": [result.__dict__ | {"artifact_path": str(result.artifact_path)} for result in results]}, indent=2))
    if args.mlflow:
        print("Optional MLflow logging complete. Registry artifacts are not wired into runtime inference.")
    print("Training scaffold complete. Artifacts are not wired into runtime inference.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
