from __future__ import annotations

from rul_service.domain.cold_start import SHELF_LIFE_HOURS
from rul_service.domain.models import Commodity, FeatureVector, RulPrediction

UNKNOWN_COMMODITY_BASELINE_HOURS = 72.0


def parse_commodity(value: str) -> Commodity | None:
    normalized = value.strip().lower()
    for commodity in Commodity:
        if commodity.value == normalized:
            return commodity
    return None


def rule_based_fallback(features: FeatureVector) -> RulPrediction:
    base_hours = UNKNOWN_COMMODITY_BASELINE_HOURS
    if known := parse_commodity(features.commodity_class):
        base_hours = SHELF_LIFE_HOURS[known] * 0.55

    damage_penalty = (
        features.thermal_dose * 4.0
        + features.degree_hours * 2.0
        + features.excursion_magnitude_c * 3.0
        + features.door_open_count * 1.5
        + abs(features.humidity_deviation) * 0.25
    )
    point = max(0.0, base_hours - features.time_in_transit_hours - damage_penalty)
    lower = max(0.0, point * 0.5)
    upper = max(lower, point * 1.25)
    return RulPrediction(
        batch_id=features.batch_id,
        container_id=features.container_id,
        commodity_class=features.commodity_class,
        point_estimate_hours=point,
        lower_bound_hours=lower,
        upper_bound_hours=upper,
        confidence=0.25,
        model_version="rule-fallback:unknown-commodity",
        feature_snapshot=features.snapshot(),
        low_confidence_reason="out_of_distribution_commodity",
        flags=("ood_commodity", "rule_fallback", "low_confidence"),
    )
