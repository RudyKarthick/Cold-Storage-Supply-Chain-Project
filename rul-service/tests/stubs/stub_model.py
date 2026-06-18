from __future__ import annotations

from rul_service.domain.models import FeatureVector
from rul_service.domain.ports import ModelPort


class StubModel(ModelPort):
    def __init__(self, base_hours: float = 120.0) -> None:
        self._base_hours = base_hours

    @property
    def model_version(self) -> str:
        return "stub-model:v1"

    def predict_hours(self, features: FeatureVector) -> float:
        damage = (
            features.thermal_dose * 2.0
            + features.degree_hours
            + features.excursion_magnitude_c
            + features.door_open_count * 0.5
            + max(0.0, abs(features.humidity_deviation) - 5.0) * 0.1
        )
        return max(0.0, self._base_hours - features.time_in_transit_hours - damage)
