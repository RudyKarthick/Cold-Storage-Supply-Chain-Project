from __future__ import annotations

from rul_service.domain.models import FeatureVector
from rul_service.domain.rul_calculator import RulCalculator


def test_no_history_returns_conservative_low_confidence_baseline(
    calculator: RulCalculator,
    cold_start_features: FeatureVector,
) -> None:
    prediction = calculator.predict(cold_start_features)

    assert prediction.low_confidence_reason == "cold_start_low_history"
    assert "cold_start" in prediction.flags
    assert "low_confidence" in prediction.flags
    assert prediction.confidence < 0.5
    assert prediction.model_version.startswith("cold-start-baseline:mango")
    assert prediction.point_estimate_hours < 240.0
