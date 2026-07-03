#!/usr/bin/env python3
"""Train local baseline predictors from V3 synthetic prediction fixtures.

This is an offline scaffold only. It validates the fixture set, computes simple
observed-rate baselines, and writes JSON artifacts for future predictive
intelligence work. It is not used by runtime services.
"""

from __future__ import annotations

import argparse
import csv
import json
import sys
from dataclasses import dataclass
from datetime import datetime, timezone
from pathlib import Path
from statistics import mean
from typing import Iterable

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from validate_v3_prediction_fixtures import DEFAULT_FIXTURE_DIR, validate_prediction_fixtures


TRAINING_TARGETS = (
    "temperature_excursion_probability",
    "sla_breach_probability",
    "spoilage_risk",
    "telemetry_loss_probability",
)

ARTIFACT_SCHEMA_VERSION = "v3-prediction-baseline-artifact-1"

FEATURE_COLUMNS = (
    "temperatureMean",
    "temperatureMin",
    "temperatureMax",
    "temperatureVariance",
    "timeAboveLimitSeconds",
    "timeBelowLimitSeconds",
    "humidityMean",
    "humidityDeviationMean",
    "doorOpenCount",
    "telemetryCount",
    "missingTelemetrySeconds",
    "batteryVoltageMin",
    "sequenceGapCount",
    "temperatureSlope",
    "humiditySlope",
    "distanceTraveledKm",
    "dwellTimeSeconds",
    "sensorQualityScore",
    "duplicateMessageCount",
    "outOfOrderMessageCount",
)


class TrainingError(Exception):
    """Raised when the offline baseline trainer cannot produce artifacts."""


@dataclass(frozen=True)
class LabelRow:
    shipment_id: str
    container_id: str
    target: str
    value: bool
    censored: bool


def read_csv(path: Path) -> list[dict[str, str]]:
    if not path.exists():
        raise TrainingError(f"missing fixture file: {path.name}")
    with path.open(newline="", encoding="utf-8") as handle:
        return [{key: (value or "").strip() for key, value in row.items()} for row in csv.DictReader(handle)]


def parse_bool(value: str, field: str, row_id: str) -> bool:
    normalized = value.strip().lower()
    if normalized == "true":
        return True
    if normalized == "false":
        return False
    raise TrainingError(f"{row_id}: invalid boolean in {field}: {value}")


def parse_float(value: str) -> float | None:
    if value == "":
        return None
    try:
        return float(value)
    except ValueError:
        return None


def metadata(input_dir: Path) -> dict[str, object]:
    generated_at = datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")
    return {
        "artifactSchemaVersion": ARTIFACT_SCHEMA_VERSION,
        "artifactVersion": f"baseline-{generated_at.replace(':', '').replace('-', '')}",
        "fixtureBacked": True,
        "productionData": False,
        "modelType": "baseline",
        "trainingData": "synthetic",
        "runtimeServing": False,
        "generatedAt": generated_at,
        "inputDir": str(input_dir),
        "trainer": "scripts/train_v3_prediction_baseline.py",
    }


def load_labels(input_dir: Path) -> list[LabelRow]:
    rows = read_csv(input_dir / "labels.csv")
    labels: list[LabelRow] = []
    for row in rows:
        row_id = row.get("labelId", "label row")
        labels.append(
            LabelRow(
                shipment_id=row.get("shipmentId", ""),
                container_id=row.get("containerId", ""),
                target=row.get("predictionTarget", ""),
                value=parse_bool(row.get("labelValue", ""), "labelValue", row_id),
                censored=parse_bool(row.get("censoringFlag", ""), "censoringFlag", row_id),
            )
        )
    return labels


def rows_by_shipment(rows: Iterable[dict[str, str]]) -> dict[str, dict[str, str]]:
    return {row.get("shipmentId", ""): row for row in rows if row.get("shipmentId")}


def numeric_summary(rows: list[dict[str, str]]) -> dict[str, dict[str, float | int]]:
    summary: dict[str, dict[str, float | int]] = {}
    for column in FEATURE_COLUMNS:
        values = [value for value in (parse_float(row.get(column, "")) for row in rows) if value is not None]
        if not values:
            continue
        summary[column] = {
            "count": len(values),
            "mean": round(mean(values), 6),
            "min": round(min(values), 6),
            "max": round(max(values), 6),
        }
    return summary


def target_feature_means(labels: list[LabelRow], telemetry_by_shipment: dict[str, dict[str, str]]) -> dict[str, object]:
    result: dict[str, object] = {}
    for target in TRAINING_TARGETS:
        target_labels = [label for label in labels if label.target == target and not label.censored]
        positive_shipments = {label.shipment_id for label in target_labels if label.value}
        negative_shipments = {label.shipment_id for label in target_labels if not label.value}
        result[target] = {
            "positive": numeric_summary([telemetry_by_shipment[sid] for sid in positive_shipments if sid in telemetry_by_shipment]),
            "negative": numeric_summary([telemetry_by_shipment[sid] for sid in negative_shipments if sid in telemetry_by_shipment]),
        }
    return result


def target_metrics(labels: list[LabelRow]) -> tuple[dict[str, object], dict[str, object]]:
    model_targets: dict[str, object] = {}
    metrics_targets: dict[str, object] = {}

    for target in TRAINING_TARGETS:
        target_rows = [label for label in labels if label.target == target]
        training_rows = [label for label in target_rows if not label.censored]
        excluded_censored = len(target_rows) - len(training_rows)
        if not training_rows:
            raise TrainingError(f"{target}: no uncensored training labels available")

        positive_count = sum(1 for label in training_rows if label.value)
        negative_count = len(training_rows) - positive_count
        probability = positive_count / len(training_rows)
        predicted = probability >= 0.5
        accuracy = sum(1 for label in training_rows if label.value == predicted) / len(training_rows)

        common = {
            "trainingRowCount": len(training_rows),
            "positiveCount": positive_count,
            "negativeCount": negative_count,
            "excludedCensoredRows": excluded_censored,
            "baselineProbability": round(probability, 6),
        }
        model_targets[target] = {
            **common,
            "predictionRule": "Return the observed positive-label rate from validated synthetic fixture labels.",
            "thresholdForBinaryClass": 0.5,
        }
        metrics_targets[target] = {
            **common,
            "baselineAccuracy": round(accuracy, 6),
            "predictedClass": predicted,
        }

    return model_targets, metrics_targets


def validate_before_training(input_dir: Path) -> None:
    errors = validate_prediction_fixtures(input_dir)
    if errors:
        formatted = "\n- ".join(errors)
        raise TrainingError(f"fixture validation failed before training:\n- {formatted}")


def train_baseline(input_dir: Path, output_dir: Path) -> dict[str, Path]:
    input_dir = input_dir.resolve()
    output_dir = output_dir.resolve()
    validate_before_training(input_dir)

    telemetry_rows = read_csv(input_dir / "telemetry_feature_windows.csv")
    labels = load_labels(input_dir)
    telemetry_by_shipment = rows_by_shipment(telemetry_rows)
    run_metadata = metadata(input_dir)
    model_targets, metrics_targets = target_metrics(labels)

    baseline_model = {
        "metadata": run_metadata,
        "targets": model_targets,
    }
    metrics = {
        "metadata": run_metadata,
        "targets": metrics_targets,
    }
    feature_summary = {
        "metadata": run_metadata,
        "rowCount": len(telemetry_rows),
        "features": numeric_summary(telemetry_rows),
        "targetFeatureMeans": target_feature_means(labels, telemetry_by_shipment),
    }

    output_dir.mkdir(parents=True, exist_ok=True)
    artifacts = {
        "metrics": output_dir / "metrics.json",
        "baseline_model": output_dir / "baseline_model.json",
        "feature_summary": output_dir / "feature_summary.json",
    }
    write_json(artifacts["metrics"], metrics)
    write_json(artifacts["baseline_model"], baseline_model)
    write_json(artifacts["feature_summary"], feature_summary)
    return artifacts


def write_json(path: Path, payload: dict[str, object]) -> None:
    path.write_text(json.dumps(payload, indent=2, sort_keys=True) + "\n", encoding="utf-8")


def main() -> int:
    parser = argparse.ArgumentParser(description="Train V3 offline baseline prediction artifacts from synthetic fixtures.")
    parser.add_argument("--input-dir", default=str(DEFAULT_FIXTURE_DIR), help="Directory containing V3 prediction CSV fixtures.")
    parser.add_argument("--output-dir", required=True, help="Directory where JSON artifacts will be written.")
    args = parser.parse_args()

    try:
        artifacts = train_baseline(Path(args.input_dir), Path(args.output_dir))
    except TrainingError as exc:
        print(f"V3 baseline training failed: {exc}", file=sys.stderr)
        return 1

    print("V3 baseline training complete.")
    for name, path in artifacts.items():
        print(f"- {name}: {path}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
