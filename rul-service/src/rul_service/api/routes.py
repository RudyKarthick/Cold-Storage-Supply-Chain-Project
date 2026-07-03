from __future__ import annotations

from fastapi import APIRouter, HTTPException, Request

from rul_service.api.schemas import FeatureVectorIn, RulPredictionOut, V3PredictionInferIn
from rul_service.domain.rul_calculator import RulCalculator
from rul_service.domain.v3_feature_engineering import FeatureLeakageError, validate_no_leakage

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


@router.get("/v3/predictions/health")
def v3_prediction_health(request: Request) -> dict[str, object]:
    provider = request.app.state.v3_prediction_status_provider
    return provider.prediction_health_status()


@router.post("/v3/predictions/infer")
def v3_prediction_infer(payload: V3PredictionInferIn, request: Request) -> dict[str, object]:
    try:
        validate_no_leakage(payload.features.keys())
    except FeatureLeakageError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    provider = request.app.state.v3_prediction_status_provider
    return provider.infer(dict(payload.features), payload.time_horizon_hours)


@router.post("/predict", response_model=RulPredictionOut)
def predict(payload: FeatureVectorIn, request: Request) -> RulPredictionOut:
    calculator: RulCalculator = request.app.state.rul_calculator
    prediction = calculator.predict(payload.to_domain())
    return RulPredictionOut.from_domain(prediction)
