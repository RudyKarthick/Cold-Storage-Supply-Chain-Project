from __future__ import annotations

from rul_service.domain.models import Commodity, FeatureVector, RulPrediction

SHELF_LIFE_HOURS: dict[Commodity, float] = {
    Commodity.SALMON: 240.0,
    Commodity.SHRIMP: 168.0,
    Commodity.AVOCADO: 336.0,
    Commodity.MANGO: 240.0,
    Commodity.INSULIN: 720.0,
    Commodity.VACCINE: 480.0,
}

CONSERVATIVE_BASELINE_FRACTION = 0.65
LOW_HISTORY_HOURS = 1.0


def has_low_history(features: FeatureVector) -> bool:
    return (
        features.time_in_transit_hours < LOW_HISTORY_HOURS
        and features.thermal_dose <= 0
        and features.degree_hours <= 0
        and features.excursion_count == 0
    )


def conservative_baseline(features: FeatureVector, commodity: Commodity) -> RulPrediction:
    baseline = max(
        0.0,
        (SHELF_LIFE_HOURS[commodity] * CONSERVATIVE_BASELINE_FRACTION)
        - features.time_in_transit_hours,
    )
    lower = max(0.0, baseline * 0.75)
    upper = max(lower, baseline * 1.1)
    return RulPrediction(
        batch_id=features.batch_id,
        container_id=features.container_id,
        commodity_class=features.commodity_class,
        point_estimate_hours=baseline,
        lower_bound_hours=lower,
        upper_bound_hours=upper,
        confidence=0.35,
        model_version=f"cold-start-baseline:{commodity.value}",
        feature_snapshot=features.snapshot(),
        low_confidence_reason="cold_start_low_history",
        flags=("cold_start", "low_confidence"),
    )
