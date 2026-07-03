from __future__ import annotations

from collections import Counter
from collections.abc import Iterable, Mapping
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
from types import MappingProxyType


LEAKAGE_TERMS = (
    "label",
    "actual",
    "outcome",
    "resolved",
    "closed",
    "spoiled",
    "breached",
    "failed",
)

CUSTOMER_PRIORITY_SCORES = {
    "STANDARD": 1.0,
    "HIGH": 2.0,
    "CRITICAL": 3.0,
}

COMMODITY_SENSITIVITY_SCORES = {
    "LOW": 1.0,
    "MEDIUM": 2.0,
    "HIGH": 3.0,
    "CRITICAL": 4.0,
}


class FeatureLeakageError(ValueError):
    pass


@dataclass(frozen=True)
class Measurement:
    timestamp: datetime
    value: float


@dataclass(frozen=True)
class TelemetryPacket:
    timestamp: datetime
    sequence_number: int


@dataclass(frozen=True)
class AlertEvent:
    created_at: datetime
    severity: str


@dataclass(frozen=True)
class ShipmentContext:
    planned_arrival_at: datetime
    as_of: datetime
    customer_priority: str
    commodity_sensitivity: str


@dataclass(frozen=True)
class DecisionEvent:
    decided_at: datetime
    outcome: str


@dataclass(frozen=True)
class V3PredictionFeatureVector:
    features: Mapping[str, float]

    def __post_init__(self) -> None:
        validate_no_leakage(self.features.keys())
        object.__setattr__(self, "features", MappingProxyType(dict(self.features)))


def validate_no_leakage(feature_names: Iterable[str]) -> None:
    leaked = sorted(
        name
        for name in feature_names
        if any(term in name.lower() for term in LEAKAGE_TERMS)
    )
    if leaked:
        raise FeatureLeakageError(f"leakage-like feature names are not allowed: {', '.join(leaked)}")


def rolling_mean(points: Iterable[Measurement]) -> float:
    values = [point.value for point in points]
    return sum(values) / len(values) if values else 0.0


def rolling_max(points: Iterable[Measurement]) -> float:
    values = [point.value for point in points]
    return max(values) if values else 0.0


def rolling_min(points: Iterable[Measurement]) -> float:
    values = [point.value for point in points]
    return min(values) if values else 0.0


def slope_per_hour(points: Iterable[Measurement]) -> float:
    ordered = sorted(points, key=lambda point: point.timestamp)
    if len(ordered) < 2:
        return 0.0
    first = ordered[0]
    last = ordered[-1]
    elapsed_hours = (last.timestamp - first.timestamp).total_seconds() / 3600
    if elapsed_hours <= 0:
        return 0.0
    return (last.value - first.value) / elapsed_hours


def temperature_features(points: Iterable[Measurement], setpoint_c: float) -> Mapping[str, float]:
    materialized = list(points)
    mean = rolling_mean(materialized)
    return MappingProxyType(
        {
            "temperature_rolling_mean_c": mean,
            "temperature_rolling_max_c": rolling_max(materialized),
            "temperature_rolling_min_c": rolling_min(materialized),
            "temperature_slope_c_per_hour": slope_per_hour(materialized),
            "temperature_deviation_from_setpoint_c": mean - setpoint_c,
        }
    )


def humidity_features(points: Iterable[Measurement]) -> Mapping[str, float]:
    materialized = list(points)
    return MappingProxyType(
        {
            "humidity_rolling_mean_pct": rolling_mean(materialized),
            "humidity_trend_pct_per_hour": slope_per_hour(materialized),
        }
    )


def battery_features(points: Iterable[Measurement]) -> Mapping[str, float]:
    materialized = list(points)
    return MappingProxyType(
        {
            "battery_discharge_trend_v_per_hour": slope_per_hour(materialized),
        }
    )


def telemetry_features(packets: Iterable[TelemetryPacket], expected_interval_seconds: int) -> Mapping[str, float]:
    ordered = sorted(packets, key=lambda packet: packet.timestamp)
    if not ordered:
        return MappingProxyType(
            {
                "telemetry_packet_frequency_per_hour": 0.0,
                "telemetry_missing_interval_count": 0.0,
                "telemetry_duplicate_count": 0.0,
            }
        )

    elapsed_hours = max((ordered[-1].timestamp - ordered[0].timestamp).total_seconds() / 3600, 0.0)
    frequency = len(ordered) / elapsed_hours if elapsed_hours > 0 else float(len(ordered))
    duplicate_count = sum(count - 1 for count in Counter(packet.sequence_number for packet in ordered).values() if count > 1)
    missing_count = 0
    expected_delta = timedelta(seconds=expected_interval_seconds)
    for previous, current in zip(ordered, ordered[1:]):
        gap = current.timestamp - previous.timestamp
        if gap > expected_delta:
            missing_count += max(int(gap / expected_delta) - 1, 0)

    return MappingProxyType(
        {
            "telemetry_packet_frequency_per_hour": frequency,
            "telemetry_missing_interval_count": float(missing_count),
            "telemetry_duplicate_count": float(duplicate_count),
        }
    )


def alert_features(alerts: Iterable[AlertEvent], as_of: datetime) -> Mapping[str, float]:
    materialized = list(alerts)
    last_hour = as_of - timedelta(hours=1)
    last_day = as_of - timedelta(days=1)
    return MappingProxyType(
        {
            "alerts_last_hour_count": float(sum(1 for alert in materialized if last_hour <= alert.created_at <= as_of)),
            "alerts_last_day_count": float(sum(1 for alert in materialized if last_day <= alert.created_at <= as_of)),
        }
    )


def shipment_features(context: ShipmentContext) -> Mapping[str, float]:
    remaining_hours = max((context.planned_arrival_at - context.as_of).total_seconds() / 3600, 0.0)
    return MappingProxyType(
        {
            "shipment_sla_remaining_hours": remaining_hours,
            "shipment_customer_priority_score": CUSTOMER_PRIORITY_SCORES.get(context.customer_priority.upper(), 0.0),
            "shipment_commodity_sensitivity_score": COMMODITY_SENSITIVITY_SCORES.get(
                context.commodity_sensitivity.upper(),
                0.0,
            ),
        }
    )


def decision_features(decisions: Iterable[DecisionEvent], as_of: datetime) -> Mapping[str, float]:
    del as_of
    materialized = list(decisions)
    intervention_count = sum(
        1
        for decision in materialized
        if decision.outcome.upper() in {"APPROVED", "EXECUTED", "APPROVED_EXECUTED", "INTERVENTION"}
    )
    suppression_count = sum(1 for decision in materialized if decision.outcome.upper() == "SUPPRESS")
    return MappingProxyType(
        {
            "decision_intervention_count": float(intervention_count),
            "decision_suppression_count": float(suppression_count),
        }
    )


def assemble_v3_prediction_features(
    *,
    temperature: Iterable[Measurement],
    humidity: Iterable[Measurement],
    battery: Iterable[Measurement],
    telemetry_packets: Iterable[TelemetryPacket],
    alerts: Iterable[AlertEvent],
    shipment: ShipmentContext,
    decisions: Iterable[DecisionEvent],
    setpoint_c: float,
    expected_telemetry_interval_seconds: int,
) -> V3PredictionFeatureVector:
    features: dict[str, float] = {}
    features.update(temperature_features(temperature, setpoint_c))
    features.update(humidity_features(humidity))
    features.update(battery_features(battery))
    features.update(telemetry_features(telemetry_packets, expected_telemetry_interval_seconds))
    features.update(alert_features(alerts, shipment.as_of))
    features.update(shipment_features(shipment))
    features.update(decision_features(decisions, shipment.as_of))
    return V3PredictionFeatureVector(features)


def utc_datetime(year: int, month: int, day: int, hour: int, minute: int = 0) -> datetime:
    return datetime(year, month, day, hour, minute, tzinfo=timezone.utc)
