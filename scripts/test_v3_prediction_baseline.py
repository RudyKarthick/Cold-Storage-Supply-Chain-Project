#!/usr/bin/env python3
"""Tests for the offline V3 baseline prediction trainer."""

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

from train_v3_prediction_baseline import TRAINING_TARGETS, TrainingError, train_baseline
from validate_v3_prediction_fixtures import DEFAULT_FIXTURE_DIR


class V3PredictionBaselineTrainerTest(unittest.TestCase):
    def copy_fixtures(self, tmp: Path) -> Path:
        fixture_copy = tmp / "prediction"
        shutil.copytree(DEFAULT_FIXTURE_DIR, fixture_copy)
        return fixture_copy

    def test_successful_training_writes_artifacts(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            fixtures = self.copy_fixtures(tmp)
            artifacts = train_baseline(fixtures, tmp / "out")

            self.assertEqual({"metrics", "baseline_model", "feature_summary"}, set(artifacts))
            for path in artifacts.values():
                self.assertTrue(path.exists(), f"expected artifact to exist: {path}")

            model = json.loads(artifacts["baseline_model"].read_text(encoding="utf-8"))
            self.assertEqual(set(TRAINING_TARGETS), set(model["targets"]))

    def test_artifacts_include_non_production_metadata(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            fixtures = self.copy_fixtures(tmp)
            artifacts = train_baseline(fixtures, tmp / "out")

            for artifact in artifacts.values():
                payload = json.loads(artifact.read_text(encoding="utf-8"))
                metadata = payload["metadata"]
                self.assertTrue(metadata["fixtureBacked"])
                self.assertFalse(metadata["productionData"])
                self.assertEqual("baseline", metadata["modelType"])
                self.assertEqual("synthetic", metadata["trainingData"])
                self.assertFalse(metadata["runtimeServing"])
                self.assertEqual("v3-prediction-baseline-artifact-1", metadata["artifactSchemaVersion"])
                self.assertTrue(metadata["artifactVersion"].startswith("baseline-"))

    def test_missing_fixture_file_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            fixtures = self.copy_fixtures(tmp)
            (fixtures / "labels.csv").unlink()

            with self.assertRaisesRegex(TrainingError, "fixture validation failed before training"):
                train_baseline(fixtures, tmp / "out")

    def test_invalid_fixture_fails_before_training(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            fixtures = self.copy_fixtures(tmp)
            labels_path = fixtures / "labels.csv"
            labels_path.write_text(
                labels_path.read_text(encoding="utf-8").replace(
                    "temperature_excursion_probability",
                    "unsupported_prediction_target",
                    1,
                ),
                encoding="utf-8",
            )

            with self.assertRaisesRegex(TrainingError, "invalid predictionTarget"):
                train_baseline(fixtures, tmp / "out")

    def test_feature_summary_contains_numeric_features(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            fixtures = self.copy_fixtures(tmp)
            artifacts = train_baseline(fixtures, tmp / "out")

            summary = json.loads(artifacts["feature_summary"].read_text(encoding="utf-8"))
            self.assertEqual(6, summary["rowCount"])
            self.assertIn("temperatureMean", summary["features"])
            self.assertIn("telemetry_loss_probability", summary["targetFeatureMeans"])


if __name__ == "__main__":
    unittest.main()
