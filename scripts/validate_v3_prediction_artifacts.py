#!/usr/bin/env python3
"""Validate V3 offline baseline prediction artifacts.

This validates local JSON artifacts only. It does not load artifacts into any
runtime service and does not make production model claims.
"""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from train_v3_prediction_baseline import ARTIFACT_SCHEMA_VERSION, FEATURE_COLUMNS, TRAINING_TARGETS


REQUIRED_FILES = ("metrics.json", "baseline_model.json", "feature_summary.json")
REQUIRED_METADATA = {
    "fixtureBacked": True,
    "productionData": False,
    "modelType": "baseline",
    "trainingData": "synthetic",
    "runtimeServing": False,
}
REQUIRED_METADATA_FIELDS = (
    "artifactSchemaVersion",
    "artifactVersion",
    "generatedAt",
    "inputDir",
    "trainer",
)


def load_json(path: Path, errors: list[str]) -> dict[str, Any]:
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except FileNotFoundError:
        errors.append(f"missing artifact file: {path.name}")
    except json.JSONDecodeError as exc:
        errors.append(f"{path.name}: invalid JSON: {exc}")
    return {}


def is_number(value: Any) -> bool:
    return isinstance(value, (int, float)) and not isinstance(value, bool)


def validate_metadata(file_name: str, payload: dict[str, Any], errors: list[str]) -> None:
    metadata = payload.get("metadata")
    if not isinstance(metadata, dict):
        errors.append(f"{file_name}: missing metadata object")
        return
    for field, expected in REQUIRED_METADATA.items():
        if metadata.get(field) != expected:
            errors.append(f"{file_name}: metadata.{field} must be {expected!r}")
    for field in REQUIRED_METADATA_FIELDS:
        if not metadata.get(field):
            errors.append(f"{file_name}: missing metadata.{field}")
    if metadata.get("artifactSchemaVersion") != ARTIFACT_SCHEMA_VERSION:
        errors.append(f"{file_name}: unsupported artifactSchemaVersion: {metadata.get('artifactSchemaVersion')}")


def validate_target_set(file_name: str, payload: dict[str, Any], errors: list[str]) -> dict[str, Any]:
    targets = payload.get("targets")
    if not isinstance(targets, dict):
        errors.append(f"{file_name}: missing targets object")
        return {}
    missing = sorted(set(TRAINING_TARGETS) - set(targets))
    if missing:
        errors.append(f"{file_name}: missing prediction targets: {', '.join(missing)}")
    return targets


def validate_count(value: Any, file_name: str, path: str, errors: list[str]) -> None:
    if not isinstance(value, int) or isinstance(value, bool) or value < 0:
        errors.append(f"{file_name}: {path} must be a non-negative integer")


def validate_probability(value: Any, file_name: str, path: str, errors: list[str]) -> None:
    if not is_number(value) or value < 0 or value > 1:
        errors.append(f"{file_name}: {path} must be numeric and between 0 and 1")


def validate_model_targets(payload: dict[str, Any], errors: list[str]) -> None:
    targets = validate_target_set("baseline_model.json", payload, errors)
    for target in TRAINING_TARGETS:
        config = targets.get(target)
        if not isinstance(config, dict):
            errors.append(f"baseline_model.json: target {target} must be an object")
            continue
        validate_probability(config.get("baselineProbability"), "baseline_model.json", f"targets.{target}.baselineProbability", errors)
        validate_probability(config.get("thresholdForBinaryClass"), "baseline_model.json", f"targets.{target}.thresholdForBinaryClass", errors)
        for field in ("trainingRowCount", "positiveCount", "negativeCount", "excludedCensoredRows"):
            validate_count(config.get(field), "baseline_model.json", f"targets.{target}.{field}", errors)
        if not config.get("predictionRule"):
            errors.append(f"baseline_model.json: targets.{target}.predictionRule is required")


def validate_metric_targets(payload: dict[str, Any], errors: list[str]) -> None:
    targets = validate_target_set("metrics.json", payload, errors)
    for target in TRAINING_TARGETS:
        metrics = targets.get(target)
        if not isinstance(metrics, dict):
            errors.append(f"metrics.json: target {target} must be an object")
            continue
        validate_probability(metrics.get("baselineProbability"), "metrics.json", f"targets.{target}.baselineProbability", errors)
        validate_probability(metrics.get("baselineAccuracy"), "metrics.json", f"targets.{target}.baselineAccuracy", errors)
        for field in ("trainingRowCount", "positiveCount", "negativeCount", "excludedCensoredRows"):
            validate_count(metrics.get(field), "metrics.json", f"targets.{target}.{field}", errors)
        if not isinstance(metrics.get("predictedClass"), bool):
            errors.append(f"metrics.json: targets.{target}.predictedClass must be boolean")


def validate_feature_summary(payload: dict[str, Any], errors: list[str]) -> None:
    row_count = payload.get("rowCount")
    if not isinstance(row_count, int) or row_count <= 0:
        errors.append("feature_summary.json: rowCount must be a positive integer")
    features = payload.get("features")
    if not isinstance(features, dict):
        errors.append("feature_summary.json: missing features object")
        return
    for required in ("temperatureMean", "humidityMean", "telemetryCount"):
        if required not in features:
            errors.append(f"feature_summary.json: missing expected feature summary: {required}")
    for feature_name in FEATURE_COLUMNS:
        if feature_name not in features:
            continue
        summary = features[feature_name]
        if not isinstance(summary, dict):
            errors.append(f"feature_summary.json: features.{feature_name} must be an object")
            continue
        validate_count(summary.get("count"), "feature_summary.json", f"features.{feature_name}.count", errors)
        for field in ("mean", "min", "max"):
            if not is_number(summary.get(field)):
                errors.append(f"feature_summary.json: features.{feature_name}.{field} must be numeric")
        if all(is_number(summary.get(field)) for field in ("mean", "min", "max")):
            if summary["min"] > summary["mean"] or summary["mean"] > summary["max"]:
                errors.append(f"feature_summary.json: features.{feature_name} must satisfy min <= mean <= max")
    target_feature_means = payload.get("targetFeatureMeans")
    if not isinstance(target_feature_means, dict):
        errors.append("feature_summary.json: missing targetFeatureMeans object")
    else:
        missing = sorted(set(TRAINING_TARGETS) - set(target_feature_means))
        if missing:
            errors.append(f"feature_summary.json: missing targetFeatureMeans targets: {', '.join(missing)}")


def validate_prediction_artifacts(artifact_dir: Path) -> list[str]:
    errors: list[str] = []
    artifact_dir = artifact_dir.resolve()
    payloads = {file_name: load_json(artifact_dir / file_name, errors) for file_name in REQUIRED_FILES}

    for file_name, payload in payloads.items():
        if payload:
            validate_metadata(file_name, payload, errors)

    model = payloads.get("baseline_model.json") or {}
    metrics = payloads.get("metrics.json") or {}
    summary = payloads.get("feature_summary.json") or {}
    if model:
        validate_model_targets(model, errors)
    if metrics:
        validate_metric_targets(metrics, errors)
    if summary:
        validate_feature_summary(summary, errors)

    artifact_versions = {
        payload.get("metadata", {}).get("artifactVersion")
        for payload in payloads.values()
        if isinstance(payload.get("metadata"), dict)
    }
    if len(artifact_versions) > 1:
        errors.append("artifact set: artifactVersion must match across all artifact files")
    return errors


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate V3 prediction baseline JSON artifacts.")
    parser.add_argument("--artifact-dir", required=True, help="Directory containing metrics/model/feature JSON artifacts.")
    args = parser.parse_args()

    errors = validate_prediction_artifacts(Path(args.artifact_dir))
    if errors:
        print("V3 prediction artifact validation failed:")
        for error in errors:
            print(f"- {error}")
        return 1
    print(f"V3 prediction artifact validation passed: {Path(args.artifact_dir)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
