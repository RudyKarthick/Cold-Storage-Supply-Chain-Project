#!/usr/bin/env python3
"""Evaluate V3 baseline prediction artifacts against synthetic labels.

This is an offline replay-style validation utility. It does not serve
predictions, modify runtime services, or make production ML claims.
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
from typing import Any

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from train_v3_prediction_baseline import TRAINING_TARGETS, parse_bool, read_csv
from validate_v3_prediction_artifacts import validate_prediction_artifacts
from validate_v3_prediction_fixtures import DEFAULT_FIXTURE_DIR, validate_prediction_fixtures


EVALUATION_TYPE = "offline_replay_validation"
RESULT_COLUMNS = (
    "labelId",
    "shipmentId",
    "containerId",
    "predictionTarget",
    "actualLabel",
    "predictionScore",
    "predictedLabel",
    "threshold",
    "confidence",
    "correct",
    "status",
    "fixtureBacked",
    "productionData",
    "trainingData",
    "evaluationType",
)


class EvaluationError(Exception):
    """Raised when offline prediction replay validation cannot run."""


@dataclass(frozen=True)
class EvaluationLabel:
    label_id: str
    shipment_id: str
    container_id: str
    target: str
    value: bool
    censored: bool


def utc_now() -> str:
    return datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")


def load_json(path: Path) -> dict[str, Any]:
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except FileNotFoundError as exc:
        raise EvaluationError(f"missing artifact file: {path.name}") from exc
    except json.JSONDecodeError as exc:
        raise EvaluationError(f"{path.name}: invalid JSON: {exc}") from exc


def validate_inputs(fixture_dir: Path, artifact_dir: Path) -> None:
    if not (fixture_dir / "labels.csv").exists():
        raise EvaluationError("missing fixture labels file: labels.csv")

    fixture_errors = validate_prediction_fixtures(fixture_dir)
    if fixture_errors:
        formatted = "\n- ".join(fixture_errors)
        raise EvaluationError(f"fixture validation failed before evaluation:\n- {formatted}")

    artifact_errors = validate_prediction_artifacts(artifact_dir)
    if artifact_errors:
        formatted = "\n- ".join(artifact_errors)
        raise EvaluationError(f"artifact validation failed before evaluation:\n- {formatted}")


def load_labels(fixture_dir: Path) -> list[EvaluationLabel]:
    rows = read_csv(fixture_dir / "labels.csv")
    labels: list[EvaluationLabel] = []
    for row in rows:
        label_id = row.get("labelId", "label row")
        labels.append(
            EvaluationLabel(
                label_id=label_id,
                shipment_id=row.get("shipmentId", ""),
                container_id=row.get("containerId", ""),
                target=row.get("predictionTarget", ""),
                value=parse_bool(row.get("labelValue", ""), "labelValue", label_id),
                censored=parse_bool(row.get("censoringFlag", ""), "censoringFlag", label_id),
            )
        )
    return labels


def confidence_for(score: float, target_config: dict[str, Any]) -> float:
    row_count = target_config.get("trainingRowCount")
    row_weight = min(float(row_count) / 10.0, 1.0) if isinstance(row_count, int) and row_count > 0 else 0.25
    certainty = abs(score - 0.5) * 2.0
    confidence = 0.25 + (row_weight * 0.5) + (certainty * 0.25)
    return round(max(0.1, min(1.0, confidence)), 6)


def bool_text(value: bool) -> str:
    return "true" if value else "false"


def divide_or_none(numerator: int, denominator: int) -> float | None:
    if denominator == 0:
        return None
    return round(numerator / denominator, 6)


def confidence_summary(values: list[float]) -> dict[str, float | None]:
    if not values:
        return {"min": None, "max": None, "mean": None}
    return {
        "min": round(min(values), 6),
        "max": round(max(values), 6),
        "mean": round(mean(values), 6),
    }


def evaluate_target(labels: list[EvaluationLabel], target: str, target_config: dict[str, Any]) -> tuple[dict[str, Any], dict[str, Any], list[dict[str, str]]]:
    score = float(target_config["baselineProbability"])
    threshold = float(target_config.get("thresholdForBinaryClass", 0.5))
    predicted = score >= threshold
    confidence = confidence_for(score, target_config)

    rows: list[dict[str, str]] = []
    tp = fp = tn = fn = skipped_censored = 0
    confidences: list[float] = []
    target_labels = [label for label in labels if label.target == target]

    for label in target_labels:
        if label.censored:
            skipped_censored += 1
            continue
        correct = predicted == label.value
        if predicted and label.value:
            tp += 1
        elif predicted and not label.value:
            fp += 1
        elif not predicted and label.value:
            fn += 1
        else:
            tn += 1
        confidences.append(confidence)
        rows.append(
            {
                "labelId": label.label_id,
                "shipmentId": label.shipment_id,
                "containerId": label.container_id,
                "predictionTarget": target,
                "actualLabel": bool_text(label.value),
                "predictionScore": f"{score:.6f}",
                "predictedLabel": bool_text(predicted),
                "threshold": f"{threshold:.6f}",
                "confidence": f"{confidence:.6f}",
                "correct": bool_text(correct),
                "status": "evaluated",
                "fixtureBacked": "true",
                "productionData": "false",
                "trainingData": "synthetic",
                "evaluationType": EVALUATION_TYPE,
            }
        )

    evaluated = tp + fp + tn + fn
    actual_positive = tp + fn
    actual_negative = tn + fp
    predicted_positive = tp + fp
    metrics = {
        "labelRows": len(target_labels),
        "evaluatedRows": evaluated,
        "skippedCensoredRows": skipped_censored,
        "targetCoverage": divide_or_none(evaluated, len(target_labels) - skipped_censored),
        "accuracy": divide_or_none(tp + tn, evaluated),
        "precision": divide_or_none(tp, predicted_positive),
        "recall": divide_or_none(tp, actual_positive),
        "falsePositives": fp,
        "falseNegatives": fn,
        "truePositives": tp,
        "trueNegatives": tn,
        "actualPositiveRows": actual_positive,
        "actualNegativeRows": actual_negative,
        "confidenceSummary": confidence_summary(confidences),
    }
    confusion = {
        "truePositive": tp,
        "falsePositive": fp,
        "trueNegative": tn,
        "falseNegative": fn,
        "evaluatedRows": evaluated,
    }
    return metrics, confusion, rows


def write_json(path: Path, payload: dict[str, Any]) -> None:
    path.write_text(json.dumps(payload, indent=2, sort_keys=True) + "\n", encoding="utf-8")


def write_results_csv(path: Path, rows: list[dict[str, str]]) -> None:
    with path.open("w", newline="", encoding="utf-8") as handle:
        writer = csv.DictWriter(handle, fieldnames=RESULT_COLUMNS)
        writer.writeheader()
        writer.writerows(rows)


def evaluate_baseline(fixture_dir: Path, artifact_dir: Path, output_dir: Path) -> dict[str, Path]:
    fixture_dir = fixture_dir.resolve()
    artifact_dir = artifact_dir.resolve()
    output_dir = output_dir.resolve()
    validate_inputs(fixture_dir, artifact_dir)

    labels = load_labels(fixture_dir)
    model = load_json(artifact_dir / "baseline_model.json")
    artifact_metadata = model.get("metadata", {})
    targets = model.get("targets", {})
    unsupported_labels = [
        label for label in labels if not label.censored and label.target not in targets
    ]

    target_metrics: dict[str, Any] = {}
    target_confusion: dict[str, Any] = {}
    result_rows: list[dict[str, str]] = []

    for target in TRAINING_TARGETS:
        config = targets.get(target)
        if not isinstance(config, dict):
            continue
        metrics, confusion, rows = evaluate_target(labels, target, config)
        target_metrics[target] = metrics
        target_confusion[target] = confusion
        result_rows.extend(rows)

    total_evaluated = sum(metric["evaluatedRows"] for metric in target_metrics.values())
    total_tp = sum(item["truePositive"] for item in target_confusion.values())
    total_fp = sum(item["falsePositive"] for item in target_confusion.values())
    total_tn = sum(item["trueNegative"] for item in target_confusion.values())
    total_fn = sum(item["falseNegative"] for item in target_confusion.values())
    all_confidences = [float(row["confidence"]) for row in result_rows]

    metadata = {
        "fixtureBacked": True,
        "productionData": False,
        "trainingData": "synthetic",
        "evaluationType": EVALUATION_TYPE,
        "modelType": "baseline",
        "runtimeServing": False,
        "evaluatedAt": utc_now(),
        "fixtureDir": str(fixture_dir),
        "artifactDir": str(artifact_dir),
        "evaluator": "scripts/evaluate_v3_prediction_baseline.py",
        "artifactSchemaVersion": artifact_metadata.get("artifactSchemaVersion"),
        "artifactVersion": artifact_metadata.get("artifactVersion"),
        "warning": "V3 prediction replay validation uses synthetic fixture data and baseline reference artifacts only.",
    }
    report = {
        "metadata": metadata,
        "overall": {
            "labelRows": len(labels),
            "evaluatedRows": total_evaluated,
            "unsupportedUncensoredLabelRows": len(unsupported_labels),
            "accuracy": divide_or_none(total_tp + total_tn, total_evaluated),
            "precision": divide_or_none(total_tp, total_tp + total_fp),
            "recall": divide_or_none(total_tp, total_tp + total_fn),
            "falsePositives": total_fp,
            "falseNegatives": total_fn,
            "targetCoverage": divide_or_none(total_evaluated, total_evaluated + len(unsupported_labels)),
            "confidenceSummary": confidence_summary(all_confidences),
        },
        "targetMetrics": target_metrics,
        "unsupportedLabels": [
            {
                "labelId": label.label_id,
                "shipmentId": label.shipment_id,
                "predictionTarget": label.target,
            }
            for label in unsupported_labels
        ],
    }
    confusion_summary = {
        "metadata": metadata,
        "targets": target_confusion,
        "overall": {
            "truePositive": total_tp,
            "falsePositive": total_fp,
            "trueNegative": total_tn,
            "falseNegative": total_fn,
            "evaluatedRows": total_evaluated,
        },
    }

    output_dir.mkdir(parents=True, exist_ok=True)
    paths = {
        "evaluation_report": output_dir / "evaluation_report.json",
        "prediction_results": output_dir / "prediction_results.csv",
        "confusion_summary": output_dir / "confusion_summary.json",
    }
    write_json(paths["evaluation_report"], report)
    write_results_csv(paths["prediction_results"], result_rows)
    write_json(paths["confusion_summary"], confusion_summary)
    return paths


def main() -> int:
    parser = argparse.ArgumentParser(description="Evaluate V3 baseline prediction artifacts against synthetic labels.")
    parser.add_argument("--fixture-dir", default=str(DEFAULT_FIXTURE_DIR), help="Directory containing V3 prediction CSV fixtures.")
    parser.add_argument("--artifact-dir", required=True, help="Directory containing validated baseline prediction artifacts.")
    parser.add_argument("--output-dir", required=True, help="Directory where evaluation outputs will be written.")
    args = parser.parse_args()

    try:
        outputs = evaluate_baseline(Path(args.fixture_dir), Path(args.artifact_dir), Path(args.output_dir))
    except EvaluationError as exc:
        print(f"V3 prediction replay validation failed: {exc}", file=sys.stderr)
        return 1

    print("V3 prediction replay validation complete:")
    for name, path in outputs.items():
        print(f"- {name}: {path}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
