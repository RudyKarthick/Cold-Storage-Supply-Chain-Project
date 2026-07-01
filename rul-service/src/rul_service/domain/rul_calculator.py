from __future__ import annotations

from dataclasses import replace

from rul_service.domain.cold_start import conservative_baseline, has_low_history
from rul_service.domain.explanations import build_rul_explanation
from rul_service.domain.irreversibility import IrreversibilityGuard
from rul_service.domain.models import FeatureVector, RulPrediction
from rul_service.domain.ood import parse_commodity, rule_based_fallback
from rul_service.domain.ports import ModelPort


class RulCalculator:
    def __init__(self, model: ModelPort, irreversibility_guard: IrreversibilityGuard) -> None:
        self._model = model
        self._irreversibility_guard = irreversibility_guard

    @property
    def model_version(self) -> str:
        return self._model.model_version

    def predict(self, features: FeatureVector) -> RulPrediction:
        commodity = parse_commodity(features.commodity_class)
        if commodity is None:
            prediction = rule_based_fallback(features)
            prediction = self._irreversibility_guard.enforce(
                prediction, has_logged_excursion=self._has_logged_excursion(features)
            )
            return self._with_explanation(features, prediction)

        if has_low_history(features):
            prediction = conservative_baseline(features, commodity)
            prediction = self._irreversibility_guard.enforce(
                prediction, has_logged_excursion=self._has_logged_excursion(features)
            )
            return self._with_explanation(features, prediction)

        point = max(0.0, self._model.predict_hours(features))
        uncertainty_width = self._uncertainty_width(features, point)
        lower = max(0.0, point - uncertainty_width)
        upper = max(lower, point + uncertainty_width)
        confidence = self._confidence(features)
        prediction = RulPrediction(
            batch_id=features.batch_id,
            container_id=features.container_id,
            commodity_class=features.commodity_class,
            point_estimate_hours=point,
            lower_bound_hours=lower,
            upper_bound_hours=upper,
            confidence=confidence,
            model_version=self._model.model_version,
            feature_snapshot=features.snapshot(),
            flags=(),
        )
        prediction = self._irreversibility_guard.enforce(
            prediction, has_logged_excursion=self._has_logged_excursion(features)
        )
        return self._with_explanation(features, prediction)

    def _confidence(self, features: FeatureVector) -> float:
        penalty = min(
            0.45,
            features.excursion_count * 0.03 + abs(features.humidity_deviation) * 0.002,
        )
        return max(0.5, 0.9 - penalty)

    def _uncertainty_width(self, features: FeatureVector, point: float) -> float:
        base_width = max(6.0, point * 0.1)
        risk_width = (
            features.excursion_count * 1.5
            + features.excursion_magnitude_c * 0.8
            + abs(features.humidity_deviation) * 0.1
            + features.rolling_temp_variance * 0.25
        )
        return base_width + risk_width

    def _has_logged_excursion(self, features: FeatureVector) -> bool:
        return (
            features.excursion_count > 0
            or features.thermal_dose > 0
            or features.degree_hours > 0
        )

    def _with_explanation(self, features: FeatureVector, prediction: RulPrediction) -> RulPrediction:
        return replace(prediction, explanation=build_rul_explanation(features, prediction).to_dict())


def clamp_prediction(prediction: RulPrediction, max_hours: float) -> RulPrediction:
    point = min(prediction.point_estimate_hours, max_hours)
    return replace(
        prediction,
        point_estimate_hours=point,
        lower_bound_hours=min(prediction.lower_bound_hours, point),
        upper_bound_hours=max(point, min(prediction.upper_bound_hours, max_hours)),
    )
