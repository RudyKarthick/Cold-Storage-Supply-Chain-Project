from __future__ import annotations

import pytest

from rul_service.domain.v3_feature_engineering import (
    AlertEvent,
    DecisionEvent,
    FeatureLeakageError,
    Measurement,
    ShipmentContext,
    TelemetryPacket,
    V3PredictionFeatureVector,
    alert_features,
    assemble_v3_prediction_features,
    battery_features,
    decision_features,
    humidity_features,
    shipment_features,
    telemetry_features,
    temperature_features,
    utc_datetime,
)


def test_temperature_feature_calculator() -> None:
    points = [
        Measurement(utc_datetime(2026, 7, 1, 10), 2.0),
        Measurement(utc_datetime(2026, 7, 1, 11), 4.0),
        Measurement(utc_datetime(2026, 7, 1, 12), 8.0),
    ]

    features = temperature_features(points, setpoint_c=2.0)

    assert features["temperature_rolling_mean_c"] == pytest.approx(14 / 3)
    assert features["temperature_rolling_max_c"] == 8.0
    assert features["temperature_rolling_min_c"] == 2.0
    assert features["temperature_slope_c_per_hour"] == 3.0
    assert features["temperature_deviation_from_setpoint_c"] == pytest.approx(8 / 3)


def test_humidity_feature_calculator() -> None:
    points = [
        Measurement(utc_datetime(2026, 7, 1, 10), 80.0),
        Measurement(utc_datetime(2026, 7, 1, 12), 90.0),
    ]

    features = humidity_features(points)

    assert features["humidity_rolling_mean_pct"] == 85.0
    assert features["humidity_trend_pct_per_hour"] == 5.0


def test_battery_feature_calculator() -> None:
    points = [
        Measurement(utc_datetime(2026, 7, 1, 10), 3.9),
        Measurement(utc_datetime(2026, 7, 1, 12), 3.7),
    ]

    features = battery_features(points)

    assert features["battery_discharge_trend_v_per_hour"] == pytest.approx(-0.1)


def test_telemetry_feature_calculator_counts_frequency_missing_and_duplicates() -> None:
    packets = [
        TelemetryPacket(utc_datetime(2026, 7, 1, 10, 0), 1),
        TelemetryPacket(utc_datetime(2026, 7, 1, 10, 1), 2),
        TelemetryPacket(utc_datetime(2026, 7, 1, 10, 1), 2),
        TelemetryPacket(utc_datetime(2026, 7, 1, 10, 4), 5),
    ]

    features = telemetry_features(packets, expected_interval_seconds=60)

    assert features["telemetry_packet_frequency_per_hour"] == pytest.approx(60.0)
    assert features["telemetry_missing_interval_count"] == 2.0
    assert features["telemetry_duplicate_count"] == 1.0


def test_alert_feature_calculator_counts_recent_windows() -> None:
    as_of = utc_datetime(2026, 7, 1, 12)
    alerts = [
        AlertEvent(utc_datetime(2026, 7, 1, 11, 30), "CRITICAL"),
        AlertEvent(utc_datetime(2026, 6, 30, 13, 0), "WARNING"),
        AlertEvent(utc_datetime(2026, 6, 29, 12, 0), "WARNING"),
    ]

    features = alert_features(alerts, as_of)

    assert features["alerts_last_hour_count"] == 1.0
    assert features["alerts_last_day_count"] == 2.0


def test_shipment_feature_calculator() -> None:
    context = ShipmentContext(
        planned_arrival_at=utc_datetime(2026, 7, 1, 18),
        as_of=utc_datetime(2026, 7, 1, 12),
        customer_priority="HIGH",
        commodity_sensitivity="CRITICAL",
    )

    features = shipment_features(context)

    assert features["shipment_sla_remaining_hours"] == 6.0
    assert features["shipment_customer_priority_score"] == 2.0
    assert features["shipment_commodity_sensitivity_score"] == 4.0


def test_decision_feature_calculator() -> None:
    as_of = utc_datetime(2026, 7, 1, 12)
    decisions = [
        DecisionEvent(utc_datetime(2026, 7, 1, 10), "SUPPRESS"),
        DecisionEvent(utc_datetime(2026, 7, 1, 11), "EXECUTED"),
        DecisionEvent(utc_datetime(2026, 7, 1, 12), "APPROVED_EXECUTED"),
    ]

    features = decision_features(decisions, as_of)

    assert features["decision_intervention_count"] == 2.0
    assert features["decision_suppression_count"] == 1.0


def test_feature_vector_rejects_leakage_like_names() -> None:
    with pytest.raises(FeatureLeakageError):
        V3PredictionFeatureVector({"actual_spoilage_outcome": 1.0})


def test_assembled_feature_vector_is_deterministic_and_contains_all_groups() -> None:
    as_of = utc_datetime(2026, 7, 1, 12)
    shipment = ShipmentContext(
        planned_arrival_at=utc_datetime(2026, 7, 1, 18),
        as_of=as_of,
        customer_priority="CRITICAL",
        commodity_sensitivity="HIGH",
    )

    vector = assemble_v3_prediction_features(
        temperature=[
            Measurement(utc_datetime(2026, 7, 1, 10), 2.0),
            Measurement(utc_datetime(2026, 7, 1, 12), 6.0),
        ],
        humidity=[
            Measurement(utc_datetime(2026, 7, 1, 10), 80.0),
            Measurement(utc_datetime(2026, 7, 1, 12), 84.0),
        ],
        battery=[
            Measurement(utc_datetime(2026, 7, 1, 10), 3.9),
            Measurement(utc_datetime(2026, 7, 1, 12), 3.8),
        ],
        telemetry_packets=[
            TelemetryPacket(utc_datetime(2026, 7, 1, 11, 58), 1),
            TelemetryPacket(utc_datetime(2026, 7, 1, 11, 59), 2),
            TelemetryPacket(utc_datetime(2026, 7, 1, 12, 0), 3),
        ],
        alerts=[AlertEvent(utc_datetime(2026, 7, 1, 11, 30), "CRITICAL")],
        shipment=shipment,
        decisions=[DecisionEvent(utc_datetime(2026, 7, 1, 11), "SUPPRESS")],
        setpoint_c=2.0,
        expected_telemetry_interval_seconds=60,
    )

    assert vector.features["temperature_rolling_mean_c"] == 4.0
    assert vector.features["humidity_trend_pct_per_hour"] == 2.0
    assert vector.features["battery_discharge_trend_v_per_hour"] == pytest.approx(-0.05)
    assert vector.features["alerts_last_hour_count"] == 1.0
    assert vector.features["shipment_customer_priority_score"] == 3.0
    assert vector.features["decision_suppression_count"] == 1.0
