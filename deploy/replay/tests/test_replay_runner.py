from __future__ import annotations

import json
import contextlib
import io
import tempfile
import unittest
from datetime import datetime, timezone
from pathlib import Path

import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

import replay_runner


SCENARIO_PATH = Path(__file__).resolve().parents[1] / "scenarios" / "temp-excursion-basic.json"
SIMULATOR_FIXTURE_PATH = Path(__file__).resolve().parents[1] / "scenarios" / "simulator-normal-journey.json"


class ReplayRunnerTest(unittest.TestCase):
    def test_loads_and_validates_basic_scenario(self) -> None:
        scenario = replay_runner.load_scenario(SCENARIO_PATH)

        self.assertEqual("temp-excursion-basic", scenario["scenarioId"])
        self.assertEqual("mqtt", scenario["publish"]["entrypoint"])
        self.assertEqual("reefer/carrier-replay-1/container-replay-1/telemetry", replay_runner.render_topic(scenario))

    def test_renders_core_telemetry_payload_without_replay_metadata(self) -> None:
        scenario = replay_runner.load_scenario(SCENARIO_PATH)
        started_at = datetime(2026, 6, 30, 12, 0, tzinfo=timezone.utc)

        payload = replay_runner.render_payload(scenario, scenario["events"][0], started_at)

        self.assertEqual("device-replay-1", payload["device_id"])
        self.assertEqual("container-replay-1", payload["container_id"])
        self.assertEqual(1, payload["sequence_number"])
        self.assertEqual("2026-06-30T12:00:00Z", payload["device_timestamp"])
        self.assertNotIn("replay_run_id", payload)

    def test_rejects_missing_required_metadata(self) -> None:
        scenario = replay_runner.load_scenario(SCENARIO_PATH)
        del scenario["metadata"]["deviceId"]

        with self.assertRaisesRegex(replay_runner.ScenarioValidationError, "metadata.deviceId is required"):
            replay_runner.validate_scenario(scenario)

    def test_rejects_non_mqtt_entrypoint_for_first_slice(self) -> None:
        scenario = replay_runner.load_scenario(SCENARIO_PATH)
        scenario["publish"]["entrypoint"] = "kafka"

        with self.assertRaisesRegex(replay_runner.ScenarioValidationError, "entrypoint must be mqtt"):
            replay_runner.validate_scenario(scenario)

    def test_cli_dry_run_prints_replay_run_and_payloads(self) -> None:
        with tempfile.TemporaryDirectory() as tmpdir:
            scenario_copy = Path(tmpdir) / "scenario.json"
            scenario_copy.write_text(SCENARIO_PATH.read_text(encoding="utf-8"), encoding="utf-8")

            exit_code = replay_runner.main([
                str(scenario_copy),
                "--dry-run",
                "--no-wait",
                "--replay-run-id",
                "replay-test-1",
            ])

        self.assertEqual(0, exit_code)

    def test_loads_simulator_generated_event_array_as_replay_scenario(self) -> None:
        scenario = replay_runner.load_scenario(SIMULATOR_FIXTURE_PATH)

        self.assertEqual("simulator-simulator-normal-journey", scenario["scenarioId"])
        self.assertEqual("container-sim-1", scenario["metadata"]["containerId"])
        self.assertEqual("device-sim-1", scenario["metadata"]["deviceId"])
        self.assertEqual("carrier-sim-1", scenario["metadata"]["carrierId"])
        self.assertEqual([0, 60000, 120000, 180000], [event["offsetMs"] for event in scenario["events"]])
        self.assertEqual("CELSIUS", scenario["events"][0]["temperatureUnit"])

    def test_simulator_generated_fixture_renders_existing_telemetry_payload(self) -> None:
        scenario = replay_runner.load_scenario(SIMULATOR_FIXTURE_PATH)
        started_at = datetime(2026, 6, 30, 12, 0, tzinfo=timezone.utc)

        payload = replay_runner.render_payload(scenario, scenario["events"][1], started_at)

        self.assertEqual("device-sim-1", payload["device_id"])
        self.assertEqual("container-sim-1", payload["container_id"])
        self.assertEqual(2, payload["sequence_number"])
        self.assertEqual("2026-06-30T12:01:00Z", payload["device_timestamp"])
        self.assertNotIn("carrier_id", payload)
        self.assertNotIn("replay_run_id", payload)

    def test_cli_dry_run_accepts_simulator_generated_fixture(self) -> None:
        exit_code = replay_runner.main([
            str(SIMULATOR_FIXTURE_PATH),
            "--dry-run",
            "--no-wait",
            "--replay-run-id",
            "sim-replay-test-1",
        ])

        self.assertEqual(0, exit_code)

    def test_advisory_comparison_is_reported_without_mutating_replay_payloads(self) -> None:
        scenario = replay_runner.load_scenario(SCENARIO_PATH)

        comparisons = replay_runner.advisory_comparisons(scenario)

        self.assertEqual("WARN_OPERATOR", comparisons[0]["historicalDecision"])
        self.assertEqual("NOTIFY_OPERATOR", comparisons[0]["currentAdvisoryRecommendation"])

        output = io.StringIO()
        with contextlib.redirect_stdout(output):
            exit_code = replay_runner.main([
                str(SCENARIO_PATH),
                "--dry-run",
                "--no-wait",
                "--replay-run-id",
                "replay-advisory-test-1",
                "--advisory-comparison",
            ])

        self.assertEqual(0, exit_code)
        rendered = output.getvalue()
        self.assertIn("ADVISORY_COMPARISON", rendered)
        self.assertIn("advisoryOnly=true", rendered)
        self.assertIn("historyMutated=false", rendered)
        self.assertNotIn("replay_run_id", json.loads(rendered.split("payload=", 1)[1].splitlines()[0]))


if __name__ == "__main__":
    unittest.main()
