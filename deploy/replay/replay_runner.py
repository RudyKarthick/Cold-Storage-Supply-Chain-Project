#!/usr/bin/env python3
from __future__ import annotations

import argparse
import json
import subprocess
import sys
import time
import uuid
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
from pathlib import Path
from typing import Any


REQUIRED_TOP_LEVEL = ("schemaVersion", "scenarioId", "metadata", "publish", "events")
REQUIRED_METADATA = ("containerId", "deviceId", "carrierId")
REQUIRED_PUBLISH = ("entrypoint", "topicTemplate")
REQUIRED_EVENT = (
    "sequenceNumber",
    "temperature",
    "temperatureUnit",
    "relativeHumidity",
    "latitude",
    "longitude",
    "doorOpen",
    "batteryVoltage",
)


class ScenarioValidationError(ValueError):
    pass


@dataclass(frozen=True)
class ReplayRun:
    replay_run_id: str
    scenario_id: str
    started_at: datetime
    operator: str
    entrypoint: str
    container_id: str
    device_id: str
    carrier_id: str
    time_mode: str

    def log_line(self) -> str:
        return (
            "REPLAY_RUN "
            f"replay_run_id={self.replay_run_id} "
            f"scenario_id={self.scenario_id} "
            f"entrypoint={self.entrypoint} "
            f"container_id={self.container_id} "
            f"device_id={self.device_id} "
            f"carrier_id={self.carrier_id} "
            f"started_at={self.started_at.isoformat()}"
        )


def load_scenario(path: Path) -> dict[str, Any]:
    try:
        with path.open("r", encoding="utf-8") as handle:
            scenario = json.load(handle)
    except json.JSONDecodeError as exc:
        raise ScenarioValidationError(f"invalid JSON: {exc}") from exc
    if not isinstance(scenario, dict):
        raise ScenarioValidationError("scenario must be a JSON object")
    validate_scenario(scenario)
    return scenario


def validate_scenario(scenario: dict[str, Any]) -> None:
    require_keys(scenario, REQUIRED_TOP_LEVEL, "scenario")
    if scenario["schemaVersion"] != "replay-scenario/v1":
        raise ScenarioValidationError("schemaVersion must be replay-scenario/v1")

    metadata = require_object(scenario, "metadata", "scenario")
    require_keys(metadata, REQUIRED_METADATA, "metadata")

    publish = require_object(scenario, "publish", "scenario")
    require_keys(publish, REQUIRED_PUBLISH, "publish")
    if publish["entrypoint"] != "mqtt":
        raise ScenarioValidationError("publish.entrypoint must be mqtt for the first replay slice")
    if publish.get("timeMode", "relative") != "relative":
        raise ScenarioValidationError("publish.timeMode must be relative for the first replay slice")

    events = scenario["events"]
    if not isinstance(events, list) or not events:
        raise ScenarioValidationError("events must be a non-empty array")
    previous_offset = -1
    for index, event in enumerate(events):
        if not isinstance(event, dict):
            raise ScenarioValidationError(f"events[{index}] must be an object")
        require_keys(event, REQUIRED_EVENT, f"events[{index}]")
        offset_ms = event.get("offsetMs", 0)
        if not isinstance(offset_ms, int) or offset_ms < 0:
            raise ScenarioValidationError(f"events[{index}].offsetMs must be a non-negative integer")
        if offset_ms < previous_offset:
            raise ScenarioValidationError("events must be ordered by non-decreasing offsetMs")
        previous_offset = offset_ms


def require_keys(value: dict[str, Any], keys: tuple[str, ...], label: str) -> None:
    for key in keys:
        if key not in value:
            raise ScenarioValidationError(f"{label}.{key} is required")


def require_object(value: dict[str, Any], key: str, label: str) -> dict[str, Any]:
    nested = value[key]
    if not isinstance(nested, dict):
        raise ScenarioValidationError(f"{label}.{key} must be an object")
    return nested


def build_run(scenario: dict[str, Any], replay_run_id: str | None, operator: str) -> ReplayRun:
    metadata = scenario["metadata"]
    publish = scenario["publish"]
    return ReplayRun(
        replay_run_id=replay_run_id or str(uuid.uuid4()),
        scenario_id=scenario["scenarioId"],
        started_at=datetime.now(timezone.utc),
        operator=operator,
        entrypoint=publish["entrypoint"],
        container_id=metadata["containerId"],
        device_id=metadata["deviceId"],
        carrier_id=metadata["carrierId"],
        time_mode=publish.get("timeMode", "relative"),
    )


def render_topic(scenario: dict[str, Any]) -> str:
    metadata = scenario["metadata"]
    return scenario["publish"]["topicTemplate"].format(
        carrierId=metadata["carrierId"],
        containerId=metadata["containerId"],
        deviceId=metadata["deviceId"],
    )


def render_payload(scenario: dict[str, Any], event: dict[str, Any], started_at: datetime) -> dict[str, Any]:
    metadata = scenario["metadata"]
    event_time = started_at + timedelta(milliseconds=event.get("offsetMs", 0))
    return {
        "device_id": metadata["deviceId"],
        "container_id": metadata["containerId"],
        "sequence_number": event["sequenceNumber"],
        "device_timestamp": event_time.replace(microsecond=0).isoformat().replace("+00:00", "Z"),
        "temperature": event["temperature"],
        "temperature_unit": event["temperatureUnit"],
        "relative_humidity": event["relativeHumidity"],
        "latitude": event["latitude"],
        "longitude": event["longitude"],
        "door_open": event["doorOpen"],
        "battery_voltage": event["batteryVoltage"],
    }


def publish_scenario(
    scenario: dict[str, Any],
    replay_run: ReplayRun,
    mqtt_host: str,
    mqtt_port: int,
    dry_run: bool,
    no_wait: bool,
) -> None:
    topic = render_topic(scenario)
    previous_offset = 0
    print(replay_run.log_line())
    for event in scenario["events"]:
        offset_ms = event.get("offsetMs", 0)
        if not dry_run and not no_wait and offset_ms > previous_offset:
            time.sleep((offset_ms - previous_offset) / 1000.0)
        previous_offset = offset_ms

        payload = render_payload(scenario, event, replay_run.started_at)
        payload_json = json.dumps(payload, separators=(",", ":"), sort_keys=True)
        if dry_run:
            print(f"DRY_RUN topic={topic} payload={payload_json}")
        else:
            subprocess.run(
                ["mosquitto_pub", "-h", mqtt_host, "-p", str(mqtt_port), "-t", topic, "-m", payload_json],
                check=True,
            )
            print(f"PUBLISHED topic={topic} sequence_number={payload['sequence_number']}")


def parse_args(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Replay a cold-chain incident scenario through MQTT.")
    parser.add_argument("scenario", type=Path, help="Path to replay scenario JSON")
    parser.add_argument("--dry-run", action="store_true", help="Validate and print MQTT payloads without publishing")
    parser.add_argument("--no-wait", action="store_true", help="Do not sleep between relative event offsets")
    parser.add_argument("--mqtt-host", default="localhost")
    parser.add_argument("--mqtt-port", type=int, default=1883)
    parser.add_argument("--replay-run-id", default=None)
    parser.add_argument("--operator", default="local")
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv or sys.argv[1:])
    try:
        scenario = load_scenario(args.scenario)
        replay_run = build_run(scenario, args.replay_run_id, args.operator)
        publish_scenario(
            scenario,
            replay_run,
            mqtt_host=args.mqtt_host,
            mqtt_port=args.mqtt_port,
            dry_run=args.dry_run,
            no_wait=args.no_wait,
        )
        return 0
    except ScenarioValidationError as exc:
        print(f"ERROR {exc}", file=sys.stderr)
        return 2
    except subprocess.CalledProcessError as exc:
        print(f"ERROR mosquitto_pub failed with exit code {exc.returncode}", file=sys.stderr)
        return exc.returncode


if __name__ == "__main__":
    raise SystemExit(main())
