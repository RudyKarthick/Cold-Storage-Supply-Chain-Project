from __future__ import annotations

from dataclasses import replace

from rul_service.domain.models import RulPrediction


class IrreversibilityGuard:
    def __init__(self) -> None:
        self._lowest_by_batch: dict[str, float] = {}

    def enforce(self, prediction: RulPrediction, *, has_logged_excursion: bool) -> RulPrediction:
        previous_lowest = self._lowest_by_batch.get(prediction.batch_id)
        should_track = has_logged_excursion or previous_lowest is not None

        if not should_track:
            return prediction

        if previous_lowest is None:
            self._lowest_by_batch[prediction.batch_id] = prediction.point_estimate_hours
            return prediction

        clamped_point = min(prediction.point_estimate_hours, previous_lowest)
        self._lowest_by_batch[prediction.batch_id] = clamped_point
        if clamped_point == prediction.point_estimate_hours:
            return prediction

        clamped_lower = min(prediction.lower_bound_hours, clamped_point)
        clamped_upper = min(prediction.upper_bound_hours, previous_lowest)
        clamped_upper = max(clamped_upper, clamped_point)
        return replace(
            prediction,
            point_estimate_hours=clamped_point,
            lower_bound_hours=max(0.0, clamped_lower),
            upper_bound_hours=clamped_upper,
            flags=tuple({*prediction.flags, "irreversibility_clamped"}),
        )
