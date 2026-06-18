package com.cco.events;

import com.cco.events.common.GeoPoint;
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
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SerializationRoundTripTest {

    private final ObjectMapper objectMapper = CcoObjectMapper.create();

    @Test
    void validatedTelemetryRoundTrips() throws Exception {
        var event = new ValidatedTelemetry(
                "device-1",
                "container-1",
                1001L,
                Instant.parse("2026-06-11T10:00:00Z"),
                Instant.parse("2026-06-11T10:00:01Z"),
                4.2,
                82.5,
                new GeoPoint(25.7617, -80.1918),
                false,
                3.75
        );

        var decoded = roundTrip(event, ValidatedTelemetry.class);

        assertThat(decoded).isEqualTo(event);
    }

    @Test
    void quarantinedTelemetryRoundTrips() throws Exception {
        var event = new QuarantinedTelemetry("Reading[deviceId=device-1]", "NEGATIVE_KELVIN");

        assertThat(roundTrip(event, QuarantinedTelemetry.class)).isEqualTo(event);
    }

    @Test
    void deviceAlertRoundTrips() throws Exception {
        var event = new DeviceAlert(
                "alert-1",
                "device-1",
                "container-1",
                DeviceAlert.AlertType.LOW_BATTERY,
                Instant.parse("2026-06-11T10:00:00Z"),
                Map.of("batteryVoltage", 3.2),
                null
        );

        assertThat(roundTrip(event, DeviceAlert.class)).isEqualTo(event);
    }

    @Test
    void featureVectorRoundTrips() throws Exception {
        var event = new FeatureVector(
                "batch-1",
                "container-1",
                Instant.parse("2026-06-11T11:00:00Z"),
                5.0,
                9.0,
                1L,
                4.0,
                4.0,
                5.0,
                1L,
                Duration.ofHours(1)
        );

        assertThat(roundTrip(event, FeatureVector.class)).isEqualTo(event);
    }

    @Test
    void rulPredictionRoundTrips() throws Exception {
        var event = new RulPrediction(
                "prediction-1",
                "batch-1",
                "container-1",
                "shrimp",
                12.0,
                8.0,
                18.0,
                0.72,
                "model-v1",
                Instant.parse("2026-06-11T11:00:00Z"),
                Map.of("thermal_dose", 3.0),
                "cold_start_low_history",
                List.of("low_confidence")
        );

        assertThat(roundTrip(event, RulPrediction.class)).isEqualTo(event);
    }

    @Test
    void riskTransitionRoundTrips() throws Exception {
        var event = new RiskStateTransition(
                "transition-1",
                "container-1",
                RiskLevel.WARNING,
                RiskLevel.CRITICAL,
                RiskStateTransition.TransitionReason.RUL_BREACH,
                Instant.parse("2026-06-11T11:00:00Z"),
                "prediction-1"
        );

        assertThat(roundTrip(event, RiskStateTransition.class)).isEqualTo(event);
    }

    @Test
    void agentActionProposedRoundTrips() throws Exception {
        var event = new AgentActionProposed(
                "action-1",
                "idem-1",
                "container-1",
                "carrier-1",
                "EXPEDITE",
                5,
                1,
                null,
                "critical RUL",
                Instant.parse("2026-06-11T11:00:00Z"),
                Map.of("riskLevel", "CRITICAL")
        );

        assertThat(roundTrip(event, AgentActionProposed.class)).isEqualTo(event);
    }

    @Test
    void tmsActionExecutedRoundTrips() throws Exception {
        var event = new TmsActionExecuted(
                "action-1",
                "idem-1",
                "container-1",
                "carrier-1",
                "EXPEDITE",
                TmsActionExecuted.Status.EXECUTED,
                "accepted",
                Instant.parse("2026-06-11T11:00:10Z"),
                "tms-123",
                Map.of("priority", 1)
        );

        assertThat(roundTrip(event, TmsActionExecuted.class)).isEqualTo(event);
    }

    private <T> T roundTrip(T event, Class<T> type) throws Exception {
        String json = objectMapper.writeValueAsString(event);
        return objectMapper.readValue(json, type);
    }
}
