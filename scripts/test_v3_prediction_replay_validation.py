#!/usr/bin/env python3
"""Tests for V3 offline prediction replay validation."""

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

from evaluate_v3_prediction_baseline import EvaluationError, evaluate_baseline
from train_v3_prediction_baseline import train_baseline
from validate_v3_prediction_fixtures import DEFAULT_FIXTURE_DIR


class V3PredictionReplayValidationTest(unittest.TestCase):
    def copy_fixtures(self, tmp: Path) -> Path:
        fixture_copy = tmp / "prediction"
        shutil.copytree(DEFAULT_FIXTURE_DIR, fixture_copy)
        return fixture_copy

    def train_artifacts(self, fixtures: Path, tmp: Path) -> Path:
        artifact_dir = tmp / "artifacts"
        train_baseline(fixtures, artifact_dir)
        return artifact_dir

    def test_successful_evaluation_writes_outputs(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            fixtures = self.copy_fixtures(tmp)
            artifacts = self.train_artifacts(fixtures, tmp)
            outputs = evaluate_baseline(fixtures, artifacts, tmp / "evaluation")

            self.assertEqual({"evaluation_report", "prediction_results", "confusion_summary"}, set(outputs))
            for path in outputs.values():
                self.assertTrue(path.exists(), f"expected output to exist: {path}")

            report = json.loads(outputs["evaluation_report"].read_text(encoding="utf-8"))
            self.assertIn("temperature_excursion_probability", report["targetMetrics"])
            self.assertGreater(report["overall"]["evaluatedRows"], 0)

    def test_missing_artifacts_fail_clearly(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            fixtures = self.copy_fixtures(tmp)

            with self.assertRaisesRegex(EvaluationError, "missing artifact file: metrics.json"):
                evaluate_baseline(fixtures, tmp / "missing-artifacts", tmp / "evaluation")

    def test_missing_labels_fail_clearly(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            valid_fixtures = self.copy_fixtures(tmp)
            artifacts = self.train_artifacts(valid_fixtures, tmp)
            broken_fixtures = tmp / "broken-prediction"
            shutil.copytree(DEFAULT_FIXTURE_DIR, broken_fixtures)
            (broken_fixtures / "labels.csv").unlink()

            with self.assertRaisesRegex(EvaluationError, "missing fixture labels file: labels.csv"):
                evaluate_baseline(broken_fixtures, artifacts, tmp / "evaluation")

    def test_metrics_are_generated(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            fixtures = self.copy_fixtures(tmp)
            artifacts = self.train_artifacts(fixtures, tmp)
            outputs = evaluate_baseline(fixtures, artifacts, tmp / "evaluation")

            report = json.loads(outputs["evaluation_report"].read_text(encoding="utf-8"))
            target = report["targetMetrics"]["sla_breach_probability"]
            for key in ("accuracy", "precision", "recall", "falsePositives", "falseNegatives", "targetCoverage"):
                self.assertIn(key, target)
            self.assertIn("confidenceSummary", target)
            self.assertIn("mean", target["confidenceSummary"])

            confusion = json.loads(outputs["confusion_summary"].read_text(encoding="utf-8"))
            self.assertIn("overall", confusion)
            self.assertIn("falsePositive", confusion["overall"])

    def test_outputs_preserve_synthetic_non_production_metadata(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            fixtures = self.copy_fixtures(tmp)
            artifacts = self.train_artifacts(fixtures, tmp)
            outputs = evaluate_baseline(fixtures, artifacts, tmp / "evaluation")

            report = json.loads(outputs["evaluation_report"].read_text(encoding="utf-8"))
            metadata = report["metadata"]
            self.assertTrue(metadata["fixtureBacked"])
            self.assertFalse(metadata["productionData"])
            self.assertEqual("synthetic", metadata["trainingData"])
            self.assertEqual("offline_replay_validation", metadata["evaluationType"])
            self.assertFalse(metadata["runtimeServing"])
            self.assertIn("synthetic fixture data", metadata["warning"])


if __name__ == "__main__":
    unittest.main()
