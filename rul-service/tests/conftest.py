from __future__ import annotations

import pytest

from rul_service.domain.irreversibility import IrreversibilityGuard
from rul_service.domain.models import FeatureVector
from rul_service.domain.rul_calculator import RulCalculator
from tests.stubs.stub_model import StubModel


@pytest.fixture
def sample_features() -> FeatureVector:
    return FeatureVector(
        batch_id="batch-1",
        container_id="container-1",
        commodity_class="salmon",
        rolling_temp_mean_c=2.0,
        rolling_temp_variance=0.5,
        excursion_count=1,
        excursion_magnitude_c=2.5,
        degree_hours=3.0,
        thermal_dose=3.0,
        humidity_deviation=4.0,
        door_open_count=1,
        time_in_transit_hours=12.0,
        feature_timestamp="2026-06-12T12:00:00Z",
    )


@pytest.fixture
def cold_start_features() -> FeatureVector:
    return FeatureVector(
        batch_id="batch-cold",
        container_id="container-1",
        commodity_class="mango",
        rolling_temp_mean_c=10.0,
        rolling_temp_variance=0.0,
        excursion_count=0,
        excursion_magnitude_c=0.0,
        degree_hours=0.0,
        thermal_dose=0.0,
        humidity_deviation=0.0,
        door_open_count=0,
        time_in_transit_hours=0.25,
    )


@pytest.fixture
def calculator() -> RulCalculator:
    return RulCalculator(StubModel(base_hours=120.0), IrreversibilityGuard())
