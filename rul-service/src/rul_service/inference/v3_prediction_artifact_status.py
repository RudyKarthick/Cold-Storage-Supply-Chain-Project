from __future__ import annotations

import json
from pathlib import Path
from typing import Any

ARTIFACT_SCHEMA_VERSION = "v3-prediction-baseline-artifact-1"
TRAINING_TARGETS = (
    "temperature_excursion_probability",
    "sla_breach_probability",
    "spoilage_risk",
    "telemetry_loss_probability",
)
TARGET_SIGNAL_FEATURES = {
    "temperature_excursion_probability": (
        "temperature_rolling_mean_c",
        "temperature_rolling_max_c",
        "temperature_slope_c_per_hour",
        "temperature_deviation_from_setpoint_c",
        "alerts_last_hour_count",
    ),
    "sla_breach_probability": (
        "shipment_sla_remaining_hours",
        "shipment_customer_priority_score",
        "alerts_last_day_count",
        "decision_intervention_count",
    ),
    "spoilage_risk": (
        "temperature_rolling_mean_c",
        "temperature_rolling_max_c",
        "temperature_deviation_from_setpoint_c",
        "humidity_rolling_mean_pct",
        "humidity_trend_pct_per_hour",
        "shipment_commodity_sensitivity_score",
        "alerts_last_day_count",
    ),
    "telemetry_loss_probability": (
        "telemetry_packet_frequency_per_hour",
        "telemetry_missing_interval_count",
        "telemetry_duplicate_count",
        "battery_discharge_trend_v_per_hour",
    ),
}
TARGET_BUSINESS_INTERPRETATION = {
    "temperature_excursion_probability": (
        "Operators should review whether thermal conditions are trending toward "
        "commodity limits within the requested horizon."
    ),
    "sla_breach_probability": (
        "Operators should review remaining SLA time, customer priority, and recent "
        "interventions before assuming the shipment will arrive on time."
    ),
    "spoilage_risk": (
        "Operators should review combined thermal, humidity, alert, and commodity "
        "sensitivity evidence before deciding whether escalation is needed."
    ),
    "telemetry_loss_probability": (
        "Operators should review connectivity, duplicate packets, missing intervals, "
        "and battery trend before trusting near-term telemetry continuity."
    ),
}
REQUIRED_FILES = ("metrics.json", "baseline_model.json", "feature_summary.json")
REQUIRED_METADATA = {
    "fixtureBacked": True,
    "productionData": False,
    "modelType": "baseline",
    "trainingData": "synthetic",
    "runtimeServing": False,
}


class V3PredictionStatusProvider:
    def prediction_health_status(self) -> dict[str, Any]:
        raise NotImplementedError

    def infer(self, features: dict[str, float], time_horizon_hours: float | None = None) -> dict[str, Any]:
        del features, time_horizon_hours
        return inactive_inference_response(
            reason="v3_prediction_unavailable",
            enabled=False,
            metadata=empty_metadata(),
        )


class DisabledV3PredictionStatusProvider(V3PredictionStatusProvider):
    def prediction_health_status(self) -> dict[str, Any]:
        return {
            "enabled": False,
            "artifact": {"configured": False, "exists": False, "loaded": False},
            "metadata": {
                "fixtureBacked": None,
                "productionData": None,
                "modelType": None,
                "trainingData": None,
                "runtimeServing": False,
            },
            "targetsAvailable": [],
            "fallback": {
                "active": True,
                "reason": "v3_prediction_disabled",
            },
            "inferenceAvailable": False,
        }

    def infer(self, features: dict[str, float], time_horizon_hours: float | None = None) -> dict[str, Any]:
        del features, time_horizon_hours
        return inactive_inference_response(
            reason="v3_prediction_disabled",
            enabled=False,
            metadata=empty_metadata(),
        )


class V3PredictionArtifactStatusProvider(V3PredictionStatusProvider):
    def __init__(self, artifact_path: Path | None) -> None:
        self.artifact_path = artifact_path
        self._payloads: dict[str, dict[str, Any]] = {}
        self._status = self._load_status()

    def prediction_health_status(self) -> dict[str, Any]:
        return self._status

    def infer(self, features: dict[str, float], time_horizon_hours: float | None = None) -> dict[str, Any]:
        if not self._status.get("artifact", {}).get("loaded"):
            return inactive_inference_response(
                reason=str(self._status.get("fallback", {}).get("reason") or "v3_prediction_artifacts_inactive"),
                enabled=bool(self._status.get("enabled")),
                metadata=self._status.get("metadata") if isinstance(self._status.get("metadata"), dict) else empty_metadata(),
                validation_errors=self._status.get("validationErrors") if isinstance(self._status.get("validationErrors"), list) else None,
            )

        model = self._payloads["baseline_model.json"]
        metadata = sanitized_metadata(model["metadata"])
        predictions: dict[str, dict[str, Any]] = {}
        for target in TRAINING_TARGETS:
            target_config = model["targets"][target]
            score = float(target_config["baselineProbability"])
            predictions[target] = {
                "predictionScore": score,
                "confidence": baseline_confidence(score, target_config),
                "timeHorizonHours": time_horizon_hours,
                "recommendedAction": "review_with_operator",
                "explanationSummary": (
                    "Baseline synthetic reference inference uses the observed positive-label "
                    "rate from Phase 3E fixtures; input features are accepted for contract "
                    "validation but do not alter this baseline score."
                ),
                "supportingEvidence": {
                    "trainingRowCount": target_config.get("trainingRowCount"),
                    "positiveCount": target_config.get("positiveCount"),
                    "negativeCount": target_config.get("negativeCount"),
                    "baselineProbability": score,
                    "featureCountReceived": len(features),
                },
                "explanation": prediction_explanation(
                    target=target,
                    score=score,
                    confidence=baseline_confidence(score, target_config),
                    features=features,
                    target_config=target_config,
                    time_horizon_hours=time_horizon_hours,
                ),
            }

        return {
            "active": True,
            "enabled": True,
            "predictionTargets": predictions,
            "metadata": {
                **metadata,
                "runtimeServing": True,
            },
            "fixtureBacked": True,
            "productionData": False,
            "runtimeServing": True,
            "warning": "Baseline synthetic reference inference only. Not production ML and not wired into decisions.",
            "fallback": {
                "active": False,
                "reason": None,
            },
        }

    def _load_status(self) -> dict[str, Any]:
        if self.artifact_path is None:
            return self._inactive_status(
                configured=False,
                exists=False,
                reason="v3_prediction_artifact_path_not_configured",
            )

        exists = self.artifact_path.exists()
        if not exists:
            return self._inactive_status(
                configured=True,
                exists=False,
                reason="v3_prediction_artifact_path_missing",
            )

        errors, payloads = self._validate_payloads(self.artifact_path)
        if errors:
            return self._inactive_status(
                configured=True,
                exists=True,
                reason="v3_prediction_artifacts_invalid",
                validation_errors=errors,
            )

        self._payloads = payloads
        model_metadata = payloads["baseline_model.json"]["metadata"]
        targets = sorted(payloads["baseline_model.json"]["targets"])
        return {
            "enabled": True,
            "artifact": {
                "configured": True,
                "exists": True,
                "loaded": True,
            },
            "metadata": sanitized_metadata(model_metadata),
            "targetsAvailable": targets,
            "fallback": {
                "active": False,
                "reason": None,
            },
            "inferenceAvailable": True,
            "warning": "V3 prediction inference is baseline synthetic reference only and is not wired into decisions.",
        }

    def _inactive_status(
        self,
        *,
        configured: bool,
        exists: bool,
        reason: str,
        validation_errors: list[str] | None = None,
    ) -> dict[str, Any]:
        status: dict[str, Any] = {
            "enabled": True,
            "artifact": {
                "configured": configured,
                "exists": exists,
                "loaded": False,
            },
            "metadata": {
                "fixtureBacked": None,
                "productionData": None,
                "modelType": None,
                "trainingData": None,
                "runtimeServing": False,
            },
            "targetsAvailable": [],
            "fallback": {
                "active": True,
                "reason": reason,
            },
            "inferenceAvailable": False,
        }
        if validation_errors:
            status["validationErrors"] = validation_errors
        return status

    def _validate_payloads(self, artifact_path: Path) -> tuple[list[str], dict[str, dict[str, Any]]]:
        errors: list[str] = []
        payloads: dict[str, dict[str, Any]] = {}
        for file_name in REQUIRED_FILES:
            payload = read_artifact_json(artifact_path / file_name, errors)
            if payload:
                payloads[file_name] = payload

        for file_name, payload in payloads.items():
            validate_metadata(file_name, payload, errors)

        for file_name in ("metrics.json", "baseline_model.json"):
            targets = payloads.get(file_name, {}).get("targets")
            if not isinstance(targets, dict):
                errors.append(f"{file_name}: missing targets object")
                continue
            missing = sorted(set(TRAINING_TARGETS) - set(targets))
            if missing:
                errors.append(f"{file_name}: missing prediction targets: {', '.join(missing)}")

        summary = payloads.get("feature_summary.json", {})
        if not isinstance(summary.get("features"), dict):
            errors.append("feature_summary.json: missing features object")
        if not isinstance(summary.get("targetFeatureMeans"), dict):
            errors.append("feature_summary.json: missing targetFeatureMeans object")

        return errors, payloads


def read_artifact_json(path: Path, errors: list[str]) -> dict[str, Any]:
    try:
        payload = json.loads(path.read_text(encoding="utf-8"))
    except FileNotFoundError:
        errors.append(f"missing artifact file: {path.name}")
        return {}
    except json.JSONDecodeError:
        errors.append(f"{path.name}: invalid JSON")
        return {}
    if not isinstance(payload, dict):
        errors.append(f"{path.name}: artifact root must be an object")
        return {}
    return payload


def validate_metadata(file_name: str, payload: dict[str, Any], errors: list[str]) -> None:
    metadata = payload.get("metadata")
    if not isinstance(metadata, dict):
        errors.append(f"{file_name}: missing metadata object")
        return
    if metadata.get("artifactSchemaVersion") != ARTIFACT_SCHEMA_VERSION:
        errors.append(f"{file_name}: unsupported artifactSchemaVersion")
    if not metadata.get("artifactVersion"):
        errors.append(f"{file_name}: missing artifactVersion")
    for field, expected in REQUIRED_METADATA.items():
        if metadata.get(field) != expected:
            errors.append(f"{file_name}: metadata.{field} must be {expected!r}")


def sanitized_metadata(metadata: dict[str, Any]) -> dict[str, Any]:
    return {
        "artifactSchemaVersion": metadata.get("artifactSchemaVersion"),
        "artifactVersion": metadata.get("artifactVersion"),
        "fixtureBacked": metadata.get("fixtureBacked"),
        "productionData": metadata.get("productionData"),
        "modelType": metadata.get("modelType"),
        "trainingData": metadata.get("trainingData"),
        "runtimeServing": metadata.get("runtimeServing"),
        "generatedAt": metadata.get("generatedAt"),
    }


def empty_metadata() -> dict[str, Any]:
    return {
        "artifactSchemaVersion": None,
        "artifactVersion": None,
        "fixtureBacked": None,
        "productionData": None,
        "modelType": None,
        "trainingData": None,
        "runtimeServing": False,
        "generatedAt": None,
    }


def inactive_inference_response(
    *,
    reason: str,
    enabled: bool,
    metadata: dict[str, Any],
    validation_errors: list[str] | None = None,
) -> dict[str, Any]:
    response: dict[str, Any] = {
        "active": False,
        "enabled": enabled,
        "predictionTargets": {},
        "metadata": metadata,
        "fixtureBacked": metadata.get("fixtureBacked"),
        "productionData": metadata.get("productionData"),
        "runtimeServing": False,
        "warning": "V3 prediction inference is inactive; deterministic runtime behavior remains unchanged.",
        "fallback": {
            "active": True,
            "reason": reason,
        },
    }
    if validation_errors:
        response["validationErrors"] = validation_errors
    return response


def baseline_confidence(score: float, target_config: dict[str, Any]) -> float:
    row_count = target_config.get("trainingRowCount")
    row_weight = min(float(row_count) / 10.0, 1.0) if isinstance(row_count, int) else 0.25
    certainty = abs(score - 0.5) * 2
    return round(max(0.1, min(1.0, 0.25 + row_weight * 0.5 + certainty * 0.25)), 6)


def prediction_explanation(
    *,
    target: str,
    score: float,
    confidence: float,
    features: dict[str, float],
    target_config: dict[str, Any],
    time_horizon_hours: float | None,
) -> dict[str, Any]:
    relevant_features = TARGET_SIGNAL_FEATURES.get(target, ())
    evidence_fields = {
        name: features[name]
        for name in relevant_features
        if name in features
    }
    top_signals = [
        {
            "feature": name,
            "value": value,
            "interpretation": signal_interpretation(name, value),
        }
        for name, value in evidence_fields.items()
    ]
    missing_fields = [name for name in relevant_features if name not in features]
    row_count = target_config.get("trainingRowCount")
    positive_count = target_config.get("positiveCount")
    limitations = [
        "Synthetic baseline reference only; not production ML and not SHAP/model attribution.",
        "Score is the artifact-level observed synthetic label rate, not a learned feature-dependent estimate.",
    ]
    if missing_fields:
        limitations.append(
            "Evidence is limited because these expected feature fields were not provided: "
            + ", ".join(missing_fields)
        )
    if not isinstance(row_count, int):
        limitations.append("Training row count is unavailable in the baseline artifact metadata.")

    horizon_text = f" over {time_horizon_hours:g} hours" if time_horizon_hours is not None else ""
    return {
        "summary": (
            f"{target} is {score:.3f}{horizon_text} using a deterministic synthetic "
            "baseline observed-rate rule."
        ),
        "topSignals": top_signals,
        "confidenceReason": confidence_reason(confidence, row_count, positive_count, score),
        "businessInterpretation": TARGET_BUSINESS_INTERPRETATION.get(
            target,
            "Operators should review the available evidence before taking action.",
        ),
        "limitations": limitations,
        "recommendedOperatorReview": (
            "Review the prediction with current telemetry, domain context, alerts, and operator judgment. "
            "Do not treat this synthetic baseline as an autonomous decision."
        ),
        "evidenceFieldsUsed": evidence_fields,
    }


def confidence_reason(confidence: float, row_count: object, positive_count: object, score: float) -> str:
    if isinstance(row_count, int) and isinstance(positive_count, int):
        return (
            f"Confidence {confidence:.3f} is derived from baseline certainty around score {score:.3f} "
            f"and synthetic support of {positive_count}/{row_count} positive labels."
        )
    return (
        f"Confidence {confidence:.3f} is conservative because detailed synthetic label support "
        "was not present in the artifact."
    )


def signal_interpretation(feature_name: str, value: float) -> str:
    if feature_name.startswith("temperature_"):
        return "Thermal feature included as evidence for temperature or spoilage review."
    if feature_name.startswith("humidity_"):
        return "Humidity feature included as evidence for spoilage review."
    if feature_name.startswith("telemetry_"):
        return "Telemetry continuity feature included as evidence for communication reliability review."
    if feature_name.startswith("battery_"):
        return "Battery trend included as evidence for device reliability review."
    if feature_name.startswith("alerts_"):
        return "Recent alert volume included as evidence for operational instability review."
    if feature_name.startswith("shipment_"):
        return "Shipment business-context feature included as evidence for SLA/customer impact review."
    if feature_name.startswith("decision_"):
        return "Prior decision activity included as evidence for operator workload and intervention review."
    return "Feature included as supporting evidence for operator review."
