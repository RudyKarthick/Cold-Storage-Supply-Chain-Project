package com.cco.events;

import com.cco.events.common.RiskLevel;
import com.cco.events.device.DeviceAlert;
import com.cco.events.feature.FeatureVector;
import com.cco.events.risk.RiskStateTransition;
import com.cco.events.rul.RulPrediction;
import com.cco.events.serde.CcoObjectMapper;
import com.cco.events.telemetry.QuarantinedTelemetry;
import com.cco.events.telemetry.ValidatedTelemetry;
import com.cco.events.tms.AgentActionProposed;
import com.cco.events.tms.TmsActionExecuted;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class BackwardCompatibilityTest {

    private final ObjectMapper objectMapper = CcoObjectMapper.create();

    @Test
    void readsValidatedTelemetryPayloadFromIngestionProducer() throws Exception {
        String json = """
                {
                  "deviceId": "device-1",
                  "containerId": "container-1",
                  "sequenceNumber": 1001,
                  "deviceTimestamp": "2026-06-11T10:00:00Z",
                  "ingestedAt": "2026-06-11T10:00:01Z",
                  "temperatureCelsius": 4.2,
                  "relativeHumidity": 82.5,
                  "location": {"latitude": 25.7617, "longitude": -80.1918},
                  "doorOpen": false,
                  "batteryVoltage": 3.75
                }
                """;

        ValidatedTelemetry event = objectMapper.readValue(json, ValidatedTelemetry.class);

        assertThat(event.deviceId()).isEqualTo("device-1");
        assertThat(event.location().latitude()).isEqualTo(25.7617);
    }

    @Test
    void readsQuarantinePayloadFromIngestionProducer() throws Exception {
        String json = """
                {
                  "original": "Reading[deviceId=device-1, containerId=container-1]",
                  "reason": "NEGATIVE_KELVIN"
                }
                """;

        QuarantinedTelemetry event = objectMapper.readValue(json, QuarantinedTelemetry.class);

        assertThat(event.original()).contains("device-1");
        assertThat(event.reason()).isEqualTo("NEGATIVE_KELVIN");
    }

    @Test
    void readsDeviceAlertPayloadFromDeviceRegistryProducer() throws Exception {
        String json = """
                {
                  "alertId": "alert-1",
                  "deviceId": "device-1",
                  "containerId": "container-1",
                  "type": "TELEMETRY_LOST",
                  "detectedAt": "2026-06-11T10:00:00Z",
                  "details": {"lastSeenAt": "2026-06-11T09:50:00Z"}
                }
                """;

        DeviceAlert event = objectMapper.readValue(json, DeviceAlert.class);

        assertThat(event.type()).isEqualTo(DeviceAlert.AlertType.TELEMETRY_LOST);
        assertThat(event.details()).containsKey("lastSeenAt");
    }

    @Test
    void readsDeviceAlertPayloadExpectedByRiskServiceConsumer() throws Exception {
        String json = """
                {
                  "alertId": "alert-2",
                  "deviceId": "device-2",
                  "containerId": "container-2",
                  "alertType": "TELEMETRY_LOST",
                  "occurredAt": "2026-06-11T10:00:00Z",
                  "reason": "silent"
                }
                """;

        DeviceAlert event = objectMapper.readValue(json, DeviceAlert.class);

        assertThat(event.type()).isEqualTo(DeviceAlert.AlertType.TELEMETRY_LOST);
        assertThat(event.detectedAt()).isEqualTo("2026-06-11T10:00:00Z");
        assertThat(event.reason()).isEqualTo("silent");
    }

    @Test
    void readsFeatureVectorPayloadFromFeatureServiceProducer() throws Exception {
        String json = """
                {
                  "batchId": "batch-1",
                  "containerId": "container-1",
                  "asOf": "2026-06-11T11:00:00Z",
                  "rollingTemperatureMean": 5.0,
                  "rollingTemperatureVariance": 9.0,
                  "excursionCount": 1,
                  "excursionMagnitudeCelsius": 4.0,
                  "cumulativeDegreeHours": 4.0,
                  "humidityDeviation": 5.0,
                  "doorOpenEvents": 1,
                  "timeInTransit": "PT1H"
                }
                """;

        FeatureVector event = objectMapper.readValue(json, FeatureVector.class);

        assertThat(event.batchId()).isEqualTo("batch-1");
        assertThat(event.timeInTransit()).isEqualTo(Duration.ofHours(1));
    }

    @Test
    void readsRulPredictionPayloadFromPythonRulProducer() throws Exception {
        String json = """
                {
                  "batch_id": "batch-1",
                  "container_id": "container-1",
                  "commodity_class": "shrimp",
                  "point_estimate_hours": 12.0,
                  "lower_bound_hours": 8.0,
                  "upper_bound_hours": 18.0,
                  "confidence": 0.72,
                  "model_version": "model-v1",
                  "feature_snapshot": {"thermal_dose": 3.0},
                  "low_confidence_reason": null,
                  "flags": ["low_confidence"]
                }
                """;

        RulPrediction event = objectMapper.readValue(json, RulPrediction.class);

        assertThat(event.batchId()).isEqualTo("batch-1");
        assertThat(event.modelVersion()).isEqualTo("model-v1");
        assertThat(event.flags()).containsExactly("low_confidence");
    }

    @Test
    void readsRiskTransitionPayloadFromRiskServiceProducer() throws Exception {
        String json = """
                {
                  "transitionId": "transition-1",
                  "containerId": "container-1",
                  "from": "WARNING",
                  "to": "CRITICAL",
                  "reason": "RUL_BREACH",
                  "occurredAt": "2026-06-11T11:00:00Z",
                  "predictionId": "prediction-1"
                }
                """;

        RiskStateTransition event = objectMapper.readValue(json, RiskStateTransition.class);

        assertThat(event.from()).isEqualTo(RiskLevel.WARNING);
        assertThat(event.to()).isEqualTo(RiskLevel.CRITICAL);
    }

    @Test
    void readsAgentActionProposalPayloadForTmsIntegration() throws Exception {
        String json = """
                {
                  "actionId": "action-1",
                  "idempotencyKey": "idem-1",
                  "containerId": "container-1",
                  "carrierId": "carrier-1",
                  "action": "EXPEDITE",
                  "currentPriority": 5,
                  "requestedPriority": 1,
                  "reason": "critical risk",
                  "proposedAt": "2026-06-11T11:00:00Z",
                  "metadata": {"source": "agent"}
                }
                """;

        AgentActionProposed event = objectMapper.readValue(json, AgentActionProposed.class);

        assertThat(event.actionType()).isEqualTo("EXPEDITE");
        assertThat(event.idempotencyKey()).isEqualTo("idem-1");
        assertThat(event.requestedPriority()).isEqualTo(1);
    }

    @Test
    void readsTmsActionExecutedPayloadExpectedByNotificationService() throws Exception {
        String json = """
                {
                  "actionId": "action-1",
                  "containerId": "container-1",
                  "carrierId": "carrier-1",
                  "action": "EXPEDITE",
                  "status": "EXECUTED",
                  "occurredAt": "2026-06-11T11:00:00Z"
                }
                """;

        TmsActionExecuted event = objectMapper.readValue(json, TmsActionExecuted.class);

        assertThat(event.actionType()).isEqualTo("EXPEDITE");
        assertThat(event.status()).isEqualTo(TmsActionExecuted.Status.EXECUTED);
        assertThat(event.containerId()).isEqualTo("container-1");
    }
}
