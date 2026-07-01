#!/usr/bin/env python3
from __future__ import annotations

import argparse
import json
import random
import subprocess
import sys
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
from pathlib import Path
from typing import Callable


SCENARIOS = {
    "normal-journey",
    "temperature-excursion",
    "door-open-event",
    "telemetry-loss",
    "duplicate-mqtt-messages",
    "out-of-order-messages",
}


class SimulatorError(ValueError):
    pass


@dataclass(frozen=True)
class SimulatorConfig:
    scenario: str
    seed: int
    event_count: int
    start_time: datetime
    interval_seconds: int
    device_id: str
    container_id: str
    carrier_id: str
    start_latitude: float
    start_longitude: float
    end_latitude: float
    end_longitude: float


def validate_config(config: SimulatorConfig) -> None:
    if config.scenario not in SCENARIOS:
        raise SimulatorError(f"unsupported scenario: {config.scenario}")
    if config.event_count < minimum_events(config.scenario):
        raise SimulatorError(f"{config.scenario} requires at least {minimum_events(config.scenario)} events")
    if config.interval_seconds <= 0:
        raise SimulatorError("interval_seconds must be positive")
    if not config.device_id or not config.container_id or not config.carrier_id:
        raise SimulatorError("device_id, container_id, and carrier_id are required")


def minimum_events(scenario: str) -> int:
    return {
        "normal-journey": 2,
        "temperature-excursion": 6,
        "door-open-event": 6,
        "telemetry-loss": 8,
        "duplicate-mqtt-messages": 4,
        "out-of-order-messages": 4,
    }[scenario]


def generate(config: SimulatorConfig) -> list[dict[str, object]]:
    validate_config(config)
    rng = random.Random(config.seed)
    generators: dict[str, Callable[[SimulatorConfig, random.Random], list[dict[str, object]]]] = {
        "normal-journey": generate_normal_journey,
        "temperature-excursion": generate_temperature_excursion,
        "door-open-event": generate_door_open_event,
        "telemetry-loss": generate_telemetry_loss,
        "duplicate-mqtt-messages": generate_duplicate_mqtt_messages,
        "out-of-order-messages": generate_out_of_order_messages,
    }
    return generators[config.scenario](config, rng)


def base_event(config: SimulatorConfig,
               rng: random.Random,
               index: int,
               sequence_number: int | None = None,
               timestamp: datetime | None = None,
               temperature: float = 2.0,
               humidity: float = 85.0,
               door_open: bool = False) -> dict[str, object]:
    denominator = max(1, config.event_count - 1)
    progress = min(1.0, index / denominator)
    lat = interpolate(config.start_latitude, config.end_latitude, progress) + rng.uniform(-0.0004, 0.0004)
    lon = interpolate(config.start_longitude, config.end_longitude, progress) + rng.uniform(-0.0004, 0.0004)
    event_time = timestamp or config.start_time + timedelta(seconds=config.interval_seconds * index)
    return {
        "device_id": config.device_id,
        "container_id": config.container_id,
        "sequence_number": sequence_number if sequence_number is not None else index + 1,
        "device_timestamp": format_time(event_time),
        "temperature": round(temperature + rng.uniform(-0.18, 0.18), 2),
        "temperature_unit": "CELSIUS",
        "relative_humidity": round(humidity + rng.uniform(-1.2, 1.2), 2),
        "latitude": round(lat, 6),
        "longitude": round(lon, 6),
        "door_open": door_open,
        "battery_voltage": round(3.9 - (index * 0.004), 3),
    }


def generate_normal_journey(config: SimulatorConfig, rng: random.Random) -> list[dict[str, object]]:
    return [
        base_event(config, rng, index, temperature=2.0, humidity=85.0)
        for index in range(config.event_count)
    ]


def generate_temperature_excursion(config: SimulatorConfig, rng: random.Random) -> list[dict[str, object]]:
    events = []
    peak_index = max(2, config.event_count // 2)
    for index in range(config.event_count):
        if index <= peak_index:
            temperature = interpolate(2.0, 9.0, index / peak_index)
        else:
            temperature = interpolate(9.0, 3.0, (index - peak_index) / max(1, config.event_count - peak_index - 1))
        events.append(base_event(config, rng, index, temperature=temperature, humidity=88.0))
    return events


def generate_door_open_event(config: SimulatorConfig, rng: random.Random) -> list[dict[str, object]]:
    events = []
    door_start = max(1, config.event_count // 3)
    door_end = min(config.event_count - 1, door_start + 2)
    for index in range(config.event_count):
        door_open = door_start <= index <= door_end
        temperature = 2.0 + (3.5 if door_open else max(0.0, 2.5 - abs(index - door_end)))
        events.append(base_event(config, rng, index, temperature=temperature, humidity=86.0, door_open=door_open))
    return events


def generate_telemetry_loss(config: SimulatorConfig, rng: random.Random) -> list[dict[str, object]]:
    events = []
    loss_start = config.event_count // 3
    loss_length = max(2, config.event_count // 4)
    sequence = 1
    for index in range(config.event_count):
        if loss_start <= index < loss_start + loss_length:
            continue
        timestamp = config.start_time + timedelta(seconds=config.interval_seconds * index)
        events.append(base_event(config, rng, index, sequence_number=sequence, timestamp=timestamp, temperature=2.3, humidity=84.5))
        sequence += 1
    return events


def generate_duplicate_mqtt_messages(config: SimulatorConfig, rng: random.Random) -> list[dict[str, object]]:
    events = generate_normal_journey(config, rng)
    duplicate_index = max(1, len(events) // 2)
    duplicate = dict(events[duplicate_index])
    events.insert(duplicate_index + 1, duplicate)
    return events


def generate_out_of_order_messages(config: SimulatorConfig, rng: random.Random) -> list[dict[str, object]]:
    events = generate_normal_journey(config, rng)
    anomaly_index = max(2, len(events) // 2)
    previous_time = parse_time(str(events[anomaly_index - 1]["device_timestamp"]))
    events[anomaly_index]["device_timestamp"] = format_time(previous_time - timedelta(seconds=config.interval_seconds))
    return events


def interpolate(start: float, end: float, progress: float) -> float:
    return start + ((end - start) * progress)


def format_time(value: datetime) -> str:
    return value.astimezone(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")


def parse_time(value: str) -> datetime:
    return datetime.fromisoformat(value.replace("Z", "+00:00"))


def topic(config: SimulatorConfig, topic_template: str) -> str:
    return topic_template.format(
        carrierId=config.carrier_id,
        containerId=config.container_id,
        deviceId=config.device_id,
    )


def write_output(path: Path, events: list[dict[str, object]]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(events, indent=2) + "\n", encoding="utf-8")


def publish_mqtt(events: list[dict[str, object]],
                 mqtt_topic: str,
                 mqtt_host: str,
                 mqtt_port: int,
                 dry_run: bool) -> None:
    for event in events:
        payload = json.dumps(event, separators=(",", ":"), sort_keys=True)
        if dry_run:
            print(f"DRY_RUN topic={mqtt_topic} payload={payload}")
        else:
            subprocess.run(
                ["mosquitto_pub", "-h", mqtt_host, "-p", str(mqtt_port), "-t", mqtt_topic, "-m", payload],
                check=True,
            )
            print(f"PUBLISHED topic={mqtt_topic} sequence_number={event['sequence_number']}")


def parse_args(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Generate deterministic cold-chain telemetry scenarios.")
    parser.add_argument("--scenario", required=True, choices=sorted(SCENARIOS))
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--event-count", type=int, default=12)
    parser.add_argument("--output-json", type=Path)
    parser.add_argument("--publish-mqtt", action="store_true")
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--mqtt-host", default="localhost")
    parser.add_argument("--mqtt-port", type=int, default=1883)
    parser.add_argument("--topic-template", default="reefer/{carrierId}/{containerId}/telemetry")
    parser.add_argument("--container-id", default="container-sim-1")
    parser.add_argument("--device-id", default="device-sim-1")
    parser.add_argument("--carrier-id", default="carrier-sim-1")
    parser.add_argument("--start-time", default="2026-06-30T12:00:00Z")
    parser.add_argument("--interval-seconds", type=int, default=60)
    return parser.parse_args(argv)


def config_from_args(args: argparse.Namespace) -> SimulatorConfig:
    return SimulatorConfig(
        scenario=args.scenario,
        seed=args.seed,
        event_count=args.event_count,
        start_time=parse_time(args.start_time),
        interval_seconds=args.interval_seconds,
        device_id=args.device_id,
        container_id=args.container_id,
        carrier_id=args.carrier_id,
        start_latitude=25.7617,
        start_longitude=-80.1918,
        end_latitude=26.1224,
        end_longitude=-80.1373,
    )


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv or sys.argv[1:])
    try:
        config = config_from_args(args)
        events = generate(config)
        if args.output_json:
            write_output(args.output_json, events)
            print(f"WROTE {len(events)} events to {args.output_json}")
        if args.publish_mqtt or args.dry_run:
            publish_mqtt(events, topic(config, args.topic_template), args.mqtt_host, args.mqtt_port, args.dry_run)
        if not args.output_json and not args.publish_mqtt and not args.dry_run:
            print(json.dumps(events, indent=2))
        return 0
    except (SimulatorError, ValueError) as exc:
        print(f"ERROR {exc}", file=sys.stderr)
        return 2
    except subprocess.CalledProcessError as exc:
        print(f"ERROR mosquitto_pub failed with exit code {exc.returncode}", file=sys.stderr)
        return exc.returncode


if __name__ == "__main__":
    raise SystemExit(main())
