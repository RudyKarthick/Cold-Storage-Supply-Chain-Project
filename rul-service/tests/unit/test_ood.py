from __future__ import annotations

from rul_service.domain.models import FeatureVector
from rul_service.domain.rul_calculator import RulCalculator


def test_unknown_commodity_uses_rule_fallback_low_confidence(calculator: RulCalculator) -> None:
    features = FeatureVector(
        batch_id="batch-unknown",
        container_id="container-1",
        commodity_class="dragonfruit",
        rolling_temp_mean_c=6.0,
        rolling_temp_variance=1.0,
        excursion_count=1,
        excursion_magnitude_c=2.0,
        degree_hours=4.0,
        thermal_dose=4.0,
        humidity_deviation=12.0,
        door_open_count=1,
        time_in_transit_hours=8.0,
    )

    prediction = calculator.predict(features)

    assert prediction.low_confidence_reason == "out_of_distribution_commodity"
    assert prediction.model_version == "rule-fallback:unknown-commodity"
    assert "ood_commodity" in prediction.flags
    assert "rule_fallback" in prediction.flags
    assert prediction.confidence < 0.5
    assert prediction.point_estimate_hours >= 0.0
    assert prediction.explanation is not None
    assert prediction.explanation["fallback_source"] == "out_of_distribution_commodity"
    assert "RUL-FALLBACK-OOD-COMMODITY" in prediction.explanation["rule_ids"]
