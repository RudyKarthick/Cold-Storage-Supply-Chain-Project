from __future__ import annotations

import contextlib
import io
import json
import sys
import unittest
from pathlib import Path

REPLAY_DIR = Path(__file__).resolve().parents[1]
ROOT_DIR = REPLAY_DIR.parents[1]
SIMULATOR_DIR = ROOT_DIR / "deploy" / "simulator"
REGRESSION_DIR = REPLAY_DIR / "regression"

sys.path.insert(0, str(REPLAY_DIR))
sys.path.insert(0, str(SIMULATOR_DIR))

import replay_runner
import simulator


def simulator_config(
    scenario: str,
    seed: int,
    event_count: int,
    container_id: str,
    device_id: str,
) -> simulator.SimulatorConfig:
    return simulator.SimulatorConfig(
        scenario=scenario,
        seed=seed,
        event_count=event_count,
        start_time=simulator.parse_time("2026-06-30T12:00:00Z"),
        interval_seconds=60,
        device_id=device_id,
        container_id=container_id,
        carrier_id="carrier-regression",
        start_latitude=25.7617,
        start_longitude=-80.1918,
        end_latitude=26.1224,
        end_longitude=-80.1373,
    )


class ReplayRegressionTest(unittest.TestCase):
    def test_normal_journey_golden_fixture_is_stable_and_replayable(self) -> None:
        self.assert_golden_matches_generated(
            "normal-journey.seed101.json",
            simulator_config("normal-journey", 101, 6, "container-reg-normal", "device-reg-normal"),
        )
        scenario = replay_runner.load_scenario(REGRESSION_DIR / "normal-journey.seed101.json")

        self.assertEqual("simulator-normal-journey.seed101", scenario["scenarioId"])
        self.assertEqual(6, len(scenario["events"]))
        self.assertEqual(6, self.dry_run_payload_count(REGRESSION_DIR / "normal-journey.seed101.json"))

    def test_temperature_excursion_golden_fixture_is_stable_and_replayable(self) -> None:
        self.assert_golden_matches_generated(
            "temperature-excursion.seed202.json",
            simulator_config(
                "temperature-excursion",
                202,
                8,
                "container-reg-excursion",
                "device-reg-excursion",
            ),
        )
        scenario = replay_runner.load_scenario(REGRESSION_DIR / "temperature-excursion.seed202.json")
        temperatures = [event["temperature"] for event in scenario["events"]]

        self.assertEqual(8, len(scenario["events"]))
        self.assertGreater(max(temperatures), temperatures[0])
        self.assertLess(temperatures[-1], max(temperatures))

    def test_telemetry_loss_golden_fixture_is_stable_and_replayable(self) -> None:
        self.assert_golden_matches_generated(
            "telemetry-loss.seed303.json",
            simulator_config("telemetry-loss", 303, 10, "container-reg-loss", "device-reg-loss"),
        )
        scenario = replay_runner.load_scenario(REGRESSION_DIR / "telemetry-loss.seed303.json")
        offsets = [event["offsetMs"] for event in scenario["events"]]
        gaps = [later - earlier for earlier, later in zip(offsets, offsets[1:])]

        self.assertEqual(8, len(scenario["events"]))
        self.assertGreater(max(gaps), 60000)

    def test_duplicate_mqtt_messages_remain_represented_and_replayable(self) -> None:
        events = simulator.generate(
            simulator_config("duplicate-mqtt-messages", 404, 6, "container-reg-duplicate", "device-reg-duplicate")
        )
        sequences = [event["sequence_number"] for event in events]
        scenario = replay_runner.scenario_from_simulator_events(events, Path("duplicate-mqtt-messages.json"))
        replay_runner.validate_scenario(scenario)

        self.assertGreater(len(events), 6)
        self.assertLess(len(set(sequences)), len(sequences))
        self.assertEqual(len(events), len(scenario["events"]))

    def test_out_of_order_messages_remain_represented_and_rejected_by_replay_wrapper(self) -> None:
        events = simulator.generate(
            simulator_config("out-of-order-messages", 505, 6, "container-reg-ooo", "device-reg-ooo")
        )
        timestamps = [simulator.parse_time(str(event["device_timestamp"])) for event in events]

        self.assertTrue(any(later < earlier for earlier, later in zip(timestamps, timestamps[1:])))
        with self.assertRaisesRegex(replay_runner.ScenarioValidationError, "non-decreasing device_timestamp"):
            replay_runner.scenario_from_simulator_events(events, Path("out-of-order-messages.json"))

    def assert_golden_matches_generated(self, fixture_name: str, config: simulator.SimulatorConfig) -> None:
        fixture = json.loads((REGRESSION_DIR / fixture_name).read_text(encoding="utf-8"))
        generated = simulator.generate(config)
        self.assertEqual(fixture, generated)

    def dry_run_payload_count(self, fixture_path: Path) -> int:
        output = io.StringIO()
        with contextlib.redirect_stdout(output):
            exit_code = replay_runner.main([
                str(fixture_path),
                "--dry-run",
                "--no-wait",
                "--replay-run-id",
                "regression-test",
            ])
        self.assertEqual(0, exit_code)
        return sum(1 for line in output.getvalue().splitlines() if line.startswith("DRY_RUN "))


if __name__ == "__main__":
    unittest.main()
