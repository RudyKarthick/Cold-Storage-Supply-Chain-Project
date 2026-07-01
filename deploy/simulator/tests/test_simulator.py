from __future__ import annotations

import tempfile
import unittest
from pathlib import Path

import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

import simulator


def config(scenario: str, seed: int = 7, event_count: int = 12) -> simulator.SimulatorConfig:
    return simulator.SimulatorConfig(
        scenario=scenario,
        seed=seed,
        event_count=event_count,
        start_time=simulator.parse_time("2026-06-30T12:00:00Z"),
        interval_seconds=60,
        device_id="device-test-1",
        container_id="container-test-1",
        carrier_id="carrier-test-1",
        start_latitude=25.0,
        start_longitude=-80.0,
        end_latitude=26.0,
        end_longitude=-81.0,
    )


class SimulatorTest(unittest.TestCase):
    def test_generation_is_deterministic_for_seed(self) -> None:
        first = simulator.generate(config("normal-journey", seed=123))
        second = simulator.generate(config("normal-journey", seed=123))

        self.assertEqual(first, second)
        self.assertEqual(12, len(first))
        self.assertEqual({
            "device_id",
            "container_id",
            "sequence_number",
            "device_timestamp",
            "temperature",
            "temperature_unit",
            "relative_humidity",
            "latitude",
            "longitude",
            "door_open",
            "battery_voltage",
        }, set(first[0].keys()))

    def test_duplicate_mqtt_messages_repeat_sequence_numbers(self) -> None:
        events = simulator.generate(config("duplicate-mqtt-messages", event_count=10))
        sequences = [event["sequence_number"] for event in events]

        self.assertGreater(len(events), 10)
        self.assertLess(len(set(sequences)), len(sequences))

    def test_telemetry_loss_has_missing_interval(self) -> None:
        events = simulator.generate(config("telemetry-loss", event_count=12))
        timestamps = [simulator.parse_time(str(event["device_timestamp"])) for event in events]
        gaps = [
            int((later - earlier).total_seconds())
            for earlier, later in zip(timestamps, timestamps[1:])
        ]

        self.assertLess(len(events), 12)
        self.assertGreater(max(gaps), 60)

    def test_out_of_order_messages_have_timestamp_anomaly(self) -> None:
        events = simulator.generate(config("out-of-order-messages", event_count=10))
        timestamps = [simulator.parse_time(str(event["device_timestamp"])) for event in events]

        self.assertTrue(any(later < earlier for earlier, later in zip(timestamps, timestamps[1:])))

    def test_scenario_validation_rejects_too_few_events(self) -> None:
        with self.assertRaisesRegex(simulator.SimulatorError, "requires at least"):
            simulator.validate_config(config("temperature-excursion", event_count=3))

    def test_output_json_writes_compatible_event_array(self) -> None:
        events = simulator.generate(config("door-open-event", seed=9, event_count=8))
        with tempfile.TemporaryDirectory() as tmpdir:
            output = Path(tmpdir) / "events.json"
            simulator.write_output(output, events)
            content = output.read_text(encoding="utf-8")

        self.assertIn('"door_open": true', content)
        self.assertNotIn("replay_run_id", content)


if __name__ == "__main__":
    unittest.main()
