#!/usr/bin/env python3
"""Tests for the V3 prediction fixture validator using temporary broken copies."""

from __future__ import annotations

import csv
import shutil
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from validate_v3_prediction_fixtures import DEFAULT_FIXTURE_DIR, validate_prediction_fixtures


def append_duplicate_row(path: Path) -> None:
    with path.open(newline="", encoding="utf-8") as handle:
        rows = list(csv.DictReader(handle))
    with path.open("a", newline="", encoding="utf-8") as handle:
        writer = csv.DictWriter(handle, fieldnames=list(rows[0].keys()))
        writer.writerow(rows[0])


def rewrite_rows(path: Path, mutate) -> None:
    with path.open(newline="", encoding="utf-8") as handle:
        reader = csv.DictReader(handle)
        fieldnames = list(reader.fieldnames or [])
        rows = [dict(row) for row in reader]
    mutate(fieldnames, rows)
    with path.open("w", newline="", encoding="utf-8") as handle:
        writer = csv.DictWriter(handle, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(rows)


class V3PredictionFixtureValidationTest(unittest.TestCase):
    def setUp(self) -> None:
        self.tmp = tempfile.TemporaryDirectory()
        self.fixture_dir = Path(self.tmp.name) / "prediction"
        shutil.copytree(DEFAULT_FIXTURE_DIR, self.fixture_dir)

    def tearDown(self) -> None:
        self.tmp.cleanup()

    def test_valid_fixtures_pass(self) -> None:
        self.assertEqual([], validate_prediction_fixtures(self.fixture_dir))

    def test_duplicate_ids_fail(self) -> None:
        append_duplicate_row(self.fixture_dir / "decisions.csv")
        errors = validate_prediction_fixtures(self.fixture_dir)
        self.assertTrue(any("duplicate decisionId" in error for error in errors))

    def test_missing_references_fail(self) -> None:
        def mutate(_fieldnames, rows):
            rows[0]["shipmentId"] = "missing-shipment"

        rewrite_rows(self.fixture_dir / "labels.csv", mutate)
        errors = validate_prediction_fixtures(self.fixture_dir)
        self.assertTrue(any("unknown shipmentId: missing-shipment" in error for error in errors))

    def test_invalid_prediction_target_fails(self) -> None:
        def mutate(_fieldnames, rows):
            rows[0]["predictionTarget"] = "future_magic_probability"

        rewrite_rows(self.fixture_dir / "labels.csv", mutate)
        errors = validate_prediction_fixtures(self.fixture_dir)
        self.assertTrue(any("invalid predictionTarget" in error for error in errors))

    def test_invalid_time_window_fails(self) -> None:
        def mutate(_fieldnames, rows):
            rows[0]["eventWindowStart"] = "2026-08-10T12:45:00Z"

        rewrite_rows(self.fixture_dir / "telemetry_feature_windows.csv", mutate)
        errors = validate_prediction_fixtures(self.fixture_dir)
        self.assertTrue(any("eventWindowStart must be <= eventWindowEnd" in error for error in errors))

    def test_leakage_columns_fail(self) -> None:
        def mutate(fieldnames, rows):
            fieldnames.append("labelValue")
            for row in rows:
                row["labelValue"] = "false"

        rewrite_rows(self.fixture_dir / "telemetry_feature_windows.csv", mutate)
        errors = validate_prediction_fixtures(self.fixture_dir)
        self.assertTrue(any("leakage-like feature columns present" in error for error in errors))


if __name__ == "__main__":
    unittest.main()
