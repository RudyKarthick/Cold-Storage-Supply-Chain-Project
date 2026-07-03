from __future__ import annotations

from fastapi.testclient import TestClient

from rul_service.main import app


def test_predict_endpoint_returns_valid_rul_schema() -> None:
    payload = {
        "batch_id": "batch-http",
        "container_id": "container-http",
        "commodity_class": "shrimp",
        "rolling_temp_mean_c": 4.0,
        "rolling_temp_variance": 0.8,
        "excursion_count": 1,
        "excursion_magnitude_c": 2.0,
        "degree_hours": 2.5,
        "thermal_dose": 2.5,
        "humidity_deviation": 5.0,
        "door_open_count": 1,
        "time_in_transit_hours": 10.0,
        "feature_timestamp": "2026-06-12T12:00:00Z",
    }

    with TestClient(app) as client:
        response = client.post("/predict", json=payload)

    assert response.status_code == 200
    body = response.json()
    assert body["batch_id"] == "batch-http"
    assert body["container_id"] == "container-http"
    assert body["commodity_class"] == "shrimp"
    assert body["lower_bound_hours"] <= body["point_estimate_hours"] <= body["upper_bound_hours"]
    assert body["confidence"] > 0
    assert body["model_version"]
    assert body["feature_snapshot"]["thermal_dose"] == 2.5


def test_v3_prediction_inference_does_not_change_predict_endpoint() -> None:
    payload = {
        "batch_id": "batch-http",
        "container_id": "container-http",
        "commodity_class": "shrimp",
        "rolling_temp_mean_c": 4.0,
        "rolling_temp_variance": 0.8,
        "excursion_count": 1,
        "excursion_magnitude_c": 2.0,
        "degree_hours": 2.5,
        "thermal_dose": 2.5,
        "humidity_deviation": 5.0,
        "door_open_count": 1,
        "time_in_transit_hours": 10.0,
    }

    with TestClient(app) as client:
        rul_response = client.post("/predict", json=payload)
        v3_response = client.post(
            "/v3/predictions/infer",
            json={"features": {"temperature_rolling_mean_c": 4.0}},
        )

    assert rul_response.status_code == 200
    assert rul_response.json()["model_version"]
    assert v3_response.status_code == 200
    assert v3_response.json()["active"] is False
    assert v3_response.json()["fallback"]["reason"] == "v3_prediction_disabled"


def test_health_and_ready_endpoints() -> None:
    with TestClient(app) as client:
        health = client.get("/health")
        ready = client.get("/ready")
        model_health = client.get("/model/health")
        prediction_health = client.get("/v3/predictions/health")

    assert health.status_code == 200
    assert health.json() == {"status": "UP"}
    assert ready.status_code == 200
    assert ready.json()["status"] == "READY"
    assert model_health.status_code == 200
    assert model_health.json()["model_loading_enabled"] is False
    assert prediction_health.status_code == 200
    assert prediction_health.json()["enabled"] is False
    assert prediction_health.json()["inferenceAvailable"] is False
