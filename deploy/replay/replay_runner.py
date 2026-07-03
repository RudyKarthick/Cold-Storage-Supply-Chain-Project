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
REQUIRED_SIMULATOR_EVENT = (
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
)
SIMULATOR_DEFAULT_CARRIER_ID = "carrier-sim-1"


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
    if isinstance(scenario, list):
        scenario = scenario_from_simulator_events(scenario, path)
    if not isinstance(scenario, dict):
        raise ScenarioValidationError("scenario must be a JSON object or simulator event array")
    validate_scenario(scenario)
    return scenario


def scenario_from_simulator_events(events: list[Any], path: Path) -> dict[str, Any]:
    if not events:
        raise ScenarioValidationError("simulator event array must be non-empty")
    for index, event in enumerate(events):
        if not isinstance(event, dict):
            raise ScenarioValidationError(f"simulator events[{index}] must be an object")
        require_keys(event, REQUIRED_SIMULATOR_EVENT, f"simulator events[{index}]")

    first_event = events[0]
    base_time = parse_event_time(first_event["device_timestamp"], "simulator events[0].device_timestamp")
    replay_events = []
    previous_offset = -1
    for index, event in enumerate(events):
        event_time = parse_event_time(event["device_timestamp"], f"simulator events[{index}].device_timestamp")
        offset_ms = int((event_time - base_time).total_seconds() * 1000)
        if offset_ms < 0:
            raise ScenarioValidationError("simulator event timestamps must not be earlier than the first event")
        if offset_ms < previous_offset:
            raise ScenarioValidationError("simulator events must be ordered by non-decreasing device_timestamp")
        previous_offset = offset_ms
        replay_events.append({
            "offsetMs": offset_ms,
            "sequenceNumber": event["sequence_number"],
            "temperature": event["temperature"],
            "temperatureUnit": event["temperature_unit"],
            "relativeHumidity": event["relative_humidity"],
            "latitude": event["latitude"],
            "longitude": event["longitude"],
            "doorOpen": event["door_open"],
            "batteryVoltage": event["battery_voltage"],
        })

    return {
        "schemaVersion": "replay-scenario/v1",
        "scenarioId": f"simulator-{path.stem}",
        "name": f"Simulator fixture: {path.stem}",
        "description": "Replay wrapper generated in memory from simulator JSON output.",
        "metadata": {
            "containerId": first_event["container_id"],
            "deviceId": first_event["device_id"],
            "carrierId": SIMULATOR_DEFAULT_CARRIER_ID,
        },
        "publish": {
            "entrypoint": "mqtt",
            "topicTemplate": "reefer/{carrierId}/{containerId}/telemetry",
            "timeMode": "relative",
        },
        "events": replay_events,
    }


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


def parse_event_time(value: Any, label: str) -> datetime:
    if not isinstance(value, str):
        raise ScenarioValidationError(f"{label} must be an ISO timestamp")
    try:
        return datetime.fromisoformat(value.replace("Z", "+00:00"))
    except ValueError as exc:
        raise ScenarioValidationError(f"{label} must be an ISO timestamp") from exc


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
    advisory_comparison: bool = False,
) -> None:
    topic = render_topic(scenario)
    previous_offset = 0
    print(replay_run.log_line())
    if advisory_comparison:
        print_advisory_comparisons(scenario)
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


def advisory_comparisons(scenario: dict[str, Any]) -> list[dict[str, Any]]:
    comparisons = scenario.get("advisoryComparisons", [])
    if comparisons is None:
        return []
    if not isinstance(comparisons, list):
        raise ScenarioValidationError("advisoryComparisons must be an array when present")
    for index, comparison in enumerate(comparisons):
        if not isinstance(comparison, dict):
            raise ScenarioValidationError(f"advisoryComparisons[{index}] must be an object")
        require_keys(
            comparison,
            ("historicalDecision", "currentAdvisoryRecommendation", "confidence", "explanation"),
            f"advisoryComparisons[{index}]",
        )
    return comparisons


def print_advisory_comparisons(scenario: dict[str, Any]) -> None:
    comparisons = advisory_comparisons(scenario)
    if not comparisons:
        print("ADVISORY_COMPARISON none advisoryOnly=true historyMutated=false")
        return
    for comparison in comparisons:
        print(
            "ADVISORY_COMPARISON "
            f"historicalDecision={comparison['historicalDecision']} "
            f"currentAdvisoryRecommendation={comparison['currentAdvisoryRecommendation']} "
            f"difference={comparison.get('difference', 'not-specified')} "
            f"confidence={comparison['confidence']} "
            f"advisoryOnly=true historyMutated=false "
            f"explanation={json.dumps(comparison['explanation'], separators=(',', ':'))}"
        )


def parse_args(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Replay a cold-chain incident scenario through MQTT.")
    parser.add_argument("scenario", type=Path, help="Path to replay scenario JSON")
    parser.add_argument("--dry-run", action="store_true", help="Validate and print MQTT payloads without publishing")
    parser.add_argument("--no-wait", action="store_true", help="Do not sleep between relative event offsets")
    parser.add_argument("--mqtt-host", default="localhost")
    parser.add_argument("--mqtt-port", type=int, default=1883)
    parser.add_argument("--replay-run-id", default=None)
    parser.add_argument("--operator", default="local")
    parser.add_argument(
        "--advisory-comparison",
        action="store_true",
        help="Print historical-decision vs current advisory recommendation metadata in dry-run output",
    )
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
            advisory_comparison=args.advisory_comparison,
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
