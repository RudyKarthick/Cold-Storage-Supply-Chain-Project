from __future__ import annotations

from rul_service.domain.models import FeatureVector
from rul_service.domain.rul_calculator import RulCalculator


def test_prediction_has_uncertainty_band_and_audit_snapshot(
    calculator: RulCalculator,
    sample_features: FeatureVector,
) -> None:
    prediction = calculator.predict(sample_features)

    assert prediction.point_estimate_hours > 0
    assert prediction.lower_bound_hours <= prediction.point_estimate_hours
    assert prediction.upper_bound_hours >= prediction.point_estimate_hours
    assert 0.0 < prediction.confidence <= 1.0
    assert prediction.model_version == "stub-model:v1"
    assert prediction.feature_snapshot["batch_id"] == "batch-1"
    assert prediction.feature_snapshot["thermal_dose"] == 3.0
    assert prediction.explanation is not None
    assert prediction.explanation["confidence_source"] == (
        "deterministic confidence penalty from excursion count and humidity deviation"
    )
    assert "RUL-DETERMINISTIC-001" in prediction.explanation["rule_ids"]
    assert any(
        item["name"] == "thermal_dose" and item["value"] == 3.0
        for item in prediction.explanation["contributing_measurements"]
    )


def test_damage_features_reduce_stub_model_rul(calculator: RulCalculator) -> None:
    mild = FeatureVector(
        batch_id="batch-mild",
        container_id="container-1",
        commodity_class="salmon",
        rolling_temp_mean_c=2.0,
        rolling_temp_variance=0.1,
        excursion_count=0,
        excursion_magnitude_c=0.0,
        degree_hours=0.0,
        thermal_dose=0.0,
        humidity_deviation=0.0,
        door_open_count=0,
        time_in_transit_hours=10.0,
    )
    damaged = FeatureVector(
        batch_id="batch-damaged",
        container_id="container-1",
        commodity_class="salmon",
        rolling_temp_mean_c=8.0,
        rolling_temp_variance=3.0,
        excursion_count=3,
        excursion_magnitude_c=8.0,
        degree_hours=12.0,
        thermal_dose=12.0,
        humidity_deviation=25.0,
        door_open_count=4,
        time_in_transit_hours=10.0,
    )

    mild_prediction = calculator.predict(mild)
    damaged_prediction = calculator.predict(damaged)

    assert damaged_prediction.point_estimate_hours < mild_prediction.point_estimate_hours
    assert damaged_prediction.upper_bound_hours - damaged_prediction.lower_bound_hours > (
        mild_prediction.upper_bound_hours - mild_prediction.lower_bound_hours
    )
    assert damaged_prediction.explanation is not None
    uncertainty = next(
        threshold
        for threshold in damaged_prediction.explanation["triggered_thresholds"]
        if threshold["rule_id"] == "RUL-UNCERTAINTY-BAND"
    )
    assert uncertainty["triggered"] is True
