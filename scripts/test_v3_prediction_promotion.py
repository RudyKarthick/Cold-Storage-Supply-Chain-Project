#!/usr/bin/env python3
"""Tests for local V3 prediction baseline promotion metadata."""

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

from promote_v3_prediction_baseline import NON_PRODUCTION_NOTICE, PromotionError, promote, rollback
from train_v3_prediction_baseline import train_baseline
from validate_v3_prediction_fixtures import DEFAULT_FIXTURE_DIR


class V3PredictionPromotionTest(unittest.TestCase):
    def train_artifacts(self, tmp: Path, name: str) -> Path:
        fixtures = tmp / f"prediction-{name}"
        shutil.copytree(DEFAULT_FIXTURE_DIR, fixtures)
        output = tmp / f"artifacts-{name}"
        train_baseline(fixtures, output)
        return output

    def force_artifact_version(self, artifact_dir: Path, version: str) -> None:
        for file_name in ("metrics.json", "baseline_model.json", "feature_summary.json"):
            path = artifact_dir / file_name
            payload = json.loads(path.read_text(encoding="utf-8"))
            payload["metadata"]["artifactVersion"] = version
            path.write_text(json.dumps(payload), encoding="utf-8")

    def test_promote_creates_registry_champion(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            artifacts = self.train_artifacts(tmp, "one")
            registry_path = tmp / "registry.json"

            registry = promote(registry_path, artifacts, "local")

            self.assertEqual("local", registry["currentChampion"]["operator"])
            self.assertFalse(registry["currentChampion"]["productionData"])
            self.assertEqual(NON_PRODUCTION_NOTICE, registry["currentChampion"]["nonProductionNotice"])
            self.assertTrue(registry_path.exists())

    def test_second_promote_moves_previous_champion_to_challengers(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            first = self.train_artifacts(tmp, "one")
            second = self.train_artifacts(tmp, "two")
            self.force_artifact_version(first, "baseline-one")
            self.force_artifact_version(second, "baseline-two")
            registry_path = tmp / "registry.json"

            promote(registry_path, first, "local")
            registry = promote(registry_path, second, "local")

            self.assertEqual("baseline-two", registry["currentChampion"]["artifactVersion"])
            self.assertEqual(["baseline-one"], [item["artifactVersion"] for item in registry["challengers"]])
            self.assertEqual(2, len(registry["promotionHistory"]))

    def test_rollback_restores_previous_champion(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            first = self.train_artifacts(tmp, "one")
            second = self.train_artifacts(tmp, "two")
            self.force_artifact_version(first, "baseline-one")
            self.force_artifact_version(second, "baseline-two")
            registry_path = tmp / "registry.json"

            promote(registry_path, first, "local")
            promote(registry_path, second, "local")
            registry = rollback(registry_path, "local")

            self.assertEqual("baseline-one", registry["currentChampion"]["artifactVersion"])
            self.assertEqual("rollback", registry["promotionHistory"][-1]["action"])

    def test_invalid_artifact_cannot_be_promoted(self) -> None:
        with tempfile.TemporaryDirectory() as temp_dir:
            tmp = Path(temp_dir)
            artifacts = self.train_artifacts(tmp, "one")
            (artifacts / "baseline_model.json").unlink()

            with self.assertRaisesRegex(PromotionError, "artifact validation failed"):
                promote(tmp / "registry.json", artifacts, "local")


if __name__ == "__main__":
    unittest.main()
