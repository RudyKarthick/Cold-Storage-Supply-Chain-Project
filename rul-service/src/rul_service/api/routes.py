from __future__ import annotations

from fastapi import APIRouter, Request

from rul_service.api.schemas import FeatureVectorIn, RulPredictionOut
from rul_service.domain.rul_calculator import RulCalculator

router = APIRouter()


@router.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP"}


@router.get("/ready")
def ready(request: Request) -> dict[str, str]:
    calculator = request.app.state.rul_calculator
    return {"status": "READY", "model_version": calculator.model_version}


@router.get("/model/health")
def model_health(request: Request) -> dict[str, object]:
    provider = request.app.state.model_status_provider
    return provider.model_health_status()


@router.post("/predict", response_model=RulPredictionOut)
def predict(payload: FeatureVectorIn, request: Request) -> RulPredictionOut:
    calculator: RulCalculator = request.app.state.rul_calculator
    prediction = calculator.predict(payload.to_domain())
    return RulPredictionOut.from_domain(prediction)
