from __future__ import annotations

from rul_service.domain.irreversibility import IrreversibilityGuard
from rul_service.domain.models import FeatureVector
from rul_service.domain.rul_calculator import RulCalculator
from tests.stubs.stub_model import StubModel


def test_rul_never_increases_after_logged_excursion() -> None:
    calculator = RulCalculator(StubModel(base_hours=150.0), IrreversibilityGuard())
    damaged = FeatureVector(
        batch_id="batch-irreversible",
        container_id="container-1",
        commodity_class="vaccine",
        rolling_temp_mean_c=12.0,
        rolling_temp_variance=5.0,
        excursion_count=2,
        excursion_magnitude_c=20.0,
        degree_hours=30.0,
        thermal_dose=30.0,
        humidity_deviation=0.0,
        door_open_count=0,
        time_in_transit_hours=24.0,
    )
    recovered = FeatureVector(
        batch_id="batch-irreversible",
        container_id="container-1",
        commodity_class="vaccine",
        rolling_temp_mean_c=-18.0,
        rolling_temp_variance=0.1,
        excursion_count=0,
        excursion_magnitude_c=0.0,
        degree_hours=0.0,
        thermal_dose=0.0,
        humidity_deviation=0.0,
        door_open_count=0,
        time_in_transit_hours=25.0,
    )

    first = calculator.predict(damaged)
    second = calculator.predict(recovered)

    assert second.point_estimate_hours <= first.point_estimate_hours
    assert "irreversibility_clamped" in second.flags
