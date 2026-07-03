#!/usr/bin/env python3
"""Tests for V3 prediction governance report generation."""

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

from evaluate_v3_prediction_baseline import evaluate_baseline
from generate_v3_prediction_governance_report import (
    GovernanceReportError,
    generate_report,
)
from promote_v3_prediction_baseline import promote
from train_v3_prediction_baseline import train_baseline
from validate_v3_prediction_fixtures import DEFAULT_FIXTURE_DIR


class V3PredictionGovernanceReportTest(unittest.TestCase):
    def prepare_inputs(self, tmp: Path) -> tuple[Path, Path]:
        fixtures = tmp / "prediction"
        artifacts = tmp / "artifacts"
        evaluation = tmp / "evaluation"
        shutil.copytree(DEFAULT_FIXTURE_DIR, fixtures)
        train_baseline(fixtures, artifacts)
        evaluate_baseline(fixtures, artifacts, evaluation)
        return artifacts, evaluation

    def test_successful_report_generation(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            artifacts, evaluation = self.prepare_inputs(tmp)
            output_md = tmp / "governance.md"
            output_json = tmp / "governance.json"

            outputs = generate_report(artifacts, evaluation, output_md, output_json=output_json)

            self.assertEqual({"markdown", "json"}, set(outputs))
            self.assertTrue(output_md.exists())
            self.assertTrue(output_json.exists())
            report = output_md.read_text(encoding="utf-8")
            self.assertIn("# V3 Prediction Governance Report", report)
            self.assertIn("## Evaluation Summary", report)
            self.assertIn("temperature_excursion_probability", report)

    def test_missing_registry_is_handled(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            artifacts, evaluation = self.prepare_inputs(tmp)
            output_md = tmp / "governance.md"

            generate_report(artifacts, evaluation, output_md, registry_path=tmp / "missing-registry.json")

            report = output_md.read_text(encoding="utf-8")
            self.assertIn("Registry status", report)
            self.assertIn("not_found", report)

    def test_registry_champion_is_reported(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            artifacts, evaluation = self.prepare_inputs(tmp)
            registry_path = tmp / "registry.json"
            registry = promote(registry_path, artifacts, "local")

            generate_report(artifacts, evaluation, tmp / "governance.md", registry_path=registry_path)

            report = (tmp / "governance.md").read_text(encoding="utf-8")
            self.assertIn(registry["currentChampion"]["artifactVersion"], report)
            self.assertIn("local", report)

    def test_missing_evaluation_files_fail_clearly(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            artifacts, evaluation = self.prepare_inputs(tmp)
            (evaluation / "evaluation_report.json").unlink()

            with self.assertRaisesRegex(GovernanceReportError, "missing evaluation file"):
                generate_report(artifacts, evaluation, tmp / "governance.md")

    def test_synthetic_non_production_warnings_included(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            artifacts, evaluation = self.prepare_inputs(tmp)
            output_json = tmp / "governance.json"

            generate_report(artifacts, evaluation, tmp / "governance.md", output_json=output_json)

            report = (tmp / "governance.md").read_text(encoding="utf-8")
            self.assertIn("Not production-ready", report)
            self.assertIn("synthetic fixture-backed reference artifacts", report)

            summary = json.loads(output_json.read_text(encoding="utf-8"))
            self.assertTrue(summary["metadata"]["fixtureBacked"])
            self.assertFalse(summary["metadata"]["productionData"])
            self.assertEqual("synthetic", summary["metadata"]["trainingData"])
            self.assertTrue(summary["metadata"]["notProductionReady"])


if __name__ == "__main__":
    unittest.main()
