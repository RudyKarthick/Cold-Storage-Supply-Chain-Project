#!/usr/bin/env python3
"""Tests for V3 prediction artifact validation."""

from __future__ import annotations

import json
import shutil
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from train_v3_prediction_baseline import train_baseline
from validate_v3_prediction_artifacts import validate_prediction_artifacts
from validate_v3_prediction_fixtures import DEFAULT_FIXTURE_DIR


class V3PredictionArtifactValidationTest(unittest.TestCase):
    def train_artifacts(self, tmp: Path) -> Path:
        fixtures = tmp / "prediction"
        shutil.copytree(DEFAULT_FIXTURE_DIR, fixtures)
        output = tmp / "artifacts"
        train_baseline(fixtures, output)
        return output

    def test_valid_artifacts_pass(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            artifact_dir = self.train_artifacts(Path(temp_dir))
            self.assertEqual([], validate_prediction_artifacts(artifact_dir))

    def test_missing_artifact_file_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            artifact_dir = self.train_artifacts(Path(temp_dir))
            (artifact_dir / "metrics.json").unlink()

            errors = validate_prediction_artifacts(artifact_dir)
            self.assertTrue(any("missing artifact file: metrics.json" in error for error in errors))

    def test_invalid_metadata_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            artifact_dir = self.train_artifacts(Path(temp_dir))
            model_path = artifact_dir / "baseline_model.json"
            model = json.loads(model_path.read_text(encoding="utf-8"))
            model["metadata"]["productionData"] = True
            model_path.write_text(json.dumps(model), encoding="utf-8")

            errors = validate_prediction_artifacts(artifact_dir)
            self.assertTrue(any("metadata.productionData must be False" in error for error in errors))

    def test_missing_target_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            artifact_dir = self.train_artifacts(Path(temp_dir))
            metrics_path = artifact_dir / "metrics.json"
            metrics = json.loads(metrics_path.read_text(encoding="utf-8"))
            metrics["targets"].pop("spoilage_risk")
            metrics_path.write_text(json.dumps(metrics), encoding="utf-8")

            errors = validate_prediction_artifacts(artifact_dir)
            self.assertTrue(any("missing prediction targets: spoilage_risk" in error for error in errors))

    def test_out_of_range_metric_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            artifact_dir = self.train_artifacts(Path(temp_dir))
            metrics_path = artifact_dir / "metrics.json"
            metrics = json.loads(metrics_path.read_text(encoding="utf-8"))
            metrics["targets"]["sla_breach_probability"]["baselineAccuracy"] = 1.5
            metrics_path.write_text(json.dumps(metrics), encoding="utf-8")

            errors = validate_prediction_artifacts(artifact_dir)
            self.assertTrue(any("baselineAccuracy must be numeric and between 0 and 1" in error for error in errors))


if __name__ == "__main__":
    unittest.main()
