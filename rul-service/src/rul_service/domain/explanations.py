from __future__ import annotations

from dataclasses import asdict, dataclass
from typing import Any

from rul_service.domain.models import FeatureVector, RulPrediction


@dataclass(frozen=True)
class TriggeredThreshold:
    rule_id: str
    name: str
    observed: float | int | str | None
    threshold: float | int | str | None
    operator: str
    triggered: bool


@dataclass(frozen=True)
class ContributingMeasurement:
    name: str
    value: float | int | str | None
    unit: str | None = None


@dataclass(frozen=True)
class DecisionExplanation:
    summary: str
    triggered_thresholds: tuple[TriggeredThreshold, ...]
    contributing_measurements: tuple[ContributingMeasurement, ...]
    confidence_source: str
    fallback_source: str | None
    rule_ids: tuple[str, ...]

    def to_dict(self) -> dict[str, Any]:
        return asdict(self)


def build_rul_explanation(features: FeatureVector, prediction: RulPrediction) -> DecisionExplanation:
    rule_ids = ["RUL-DETERMINISTIC-001", "RUL-UNCERTAINTY-001"]
    fallback_source = prediction.low_confidence_reason
    summary = (
        f"RUL estimate is {prediction.point_estimate_hours:.1f}h because deterministic inputs include "
        f"thermal dose {features.thermal_dose:.2f}, {features.excursion_count} excursion(s), "
        f"{features.door_open_count} door event(s), and humidity deviation {features.humidity_deviation:.2f}%RH."
    )

    if fallback_source == "cold_start_low_history":
        summary = "Cold-start fallback used because transit history is below the minimum history threshold."
        rule_ids = ["RUL-FALLBACK-COLD-START"]
    elif fallback_source == "out_of_distribution_commodity":
        summary = "Rule fallback used because the commodity class is outside the supported deterministic commodity set."
        rule_ids = ["RUL-FALLBACK-OOD-COMMODITY"]

    triggered_thresholds = (
        TriggeredThreshold(
            "RUL-TEMP-UPSTREAM-TOLERANCE",
            "allowed_temperature",
            features.rolling_temp_mean_c,
            "resolved upstream by feature-service ontology tolerance",
            "compared_upstream",
            features.excursion_count > 0 or features.excursion_magnitude_c > 0,
        ),
        TriggeredThreshold(
            "RUL-COLD-START-HISTORY",
            "minimum_history_hours",
            features.time_in_transit_hours,
            1.0,
            ">=",
            fallback_source == "cold_start_low_history",
        ),
        TriggeredThreshold(
            "RUL-UNCERTAINTY-BAND",
            "uncertainty_width_hours",
            prediction.upper_bound_hours - prediction.lower_bound_hours,
            "deterministic width from excursion, humidity, and variance inputs",
            "computed",
            True,
        ),
    )
    measurements = (
        ContributingMeasurement("current_temperature_mean", features.rolling_temp_mean_c, "CELSIUS"),
        ContributingMeasurement("thermal_dose", features.thermal_dose, "degree_hours"),
        ContributingMeasurement("degree_hours", features.degree_hours, "degree_hours"),
        ContributingMeasurement("excursion_count", features.excursion_count, "count"),
        ContributingMeasurement("excursion_magnitude", features.excursion_magnitude_c, "CELSIUS"),
        ContributingMeasurement("door_events", features.door_open_count, "count"),
        ContributingMeasurement("humidity_deviation", features.humidity_deviation, "percent_rh"),
        ContributingMeasurement("time_in_transit", features.time_in_transit_hours, "hours"),
    )
    confidence_source = (
        "low-confidence deterministic fallback"
        if fallback_source
        else "deterministic confidence penalty from excursion count and humidity deviation"
    )
    return DecisionExplanation(
        summary=summary,
        triggered_thresholds=triggered_thresholds,
        contributing_measurements=measurements,
        confidence_source=confidence_source,
        fallback_source=fallback_source,
        rule_ids=tuple(rule_ids),
    )
