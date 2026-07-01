from __future__ import annotations

from collections.abc import Mapping
from dataclasses import dataclass, field
from enum import StrEnum
from types import MappingProxyType


class Commodity(StrEnum):
    SALMON = "salmon"
    SHRIMP = "shrimp"
    AVOCADO = "avocado"
    MANGO = "mango"
    INSULIN = "insulin"
    VACCINE = "vaccine"


@dataclass(frozen=True)
class FeatureVector:
    batch_id: str
    container_id: str
    commodity_class: str
    rolling_temp_mean_c: float
    rolling_temp_variance: float
    excursion_count: int
    excursion_magnitude_c: float
    degree_hours: float
    thermal_dose: float
    humidity_deviation: float
    door_open_count: int
    time_in_transit_hours: float
    feature_timestamp: str | None = None

    def snapshot(self) -> Mapping[str, object]:
        return MappingProxyType(
            {
                "batch_id": self.batch_id,
                "container_id": self.container_id,
                "commodity_class": self.commodity_class,
                "rolling_temp_mean_c": self.rolling_temp_mean_c,
                "rolling_temp_variance": self.rolling_temp_variance,
                "excursion_count": self.excursion_count,
                "excursion_magnitude_c": self.excursion_magnitude_c,
                "degree_hours": self.degree_hours,
                "thermal_dose": self.thermal_dose,
                "humidity_deviation": self.humidity_deviation,
                "door_open_count": self.door_open_count,
                "time_in_transit_hours": self.time_in_transit_hours,
                "feature_timestamp": self.feature_timestamp,
            }
        )


@dataclass(frozen=True)
class RulPrediction:
    batch_id: str
    container_id: str
    commodity_class: str
    point_estimate_hours: float
    lower_bound_hours: float
    upper_bound_hours: float
    confidence: float
    model_version: str
    feature_snapshot: Mapping[str, object]
    low_confidence_reason: str | None = None
    flags: tuple[str, ...] = field(default_factory=tuple)
    explanation: Mapping[str, object] | None = None
