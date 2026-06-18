package com.cco.risk.domain.service;

import com.cco.risk.domain.model.DeviceAlert;
import com.cco.risk.domain.model.RiskLevel;
import com.cco.risk.domain.model.RiskState;
import com.cco.risk.domain.model.TransitionReason;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TelemetryLostHandlerTest {

    private final TelemetryLostHandler handler = new TelemetryLostHandler();

    @Test
    void telemetryLostForcesImmediateCriticalWithoutBreachCounts() {
        var transition = handler.handle(
                new RiskState("container-lost", RiskLevel.SAFE, null, Instant.EPOCH),
                new DeviceAlert(
                        "alert-1",
                        "device-1",
                        "container-lost",
                        "TELEMETRY_LOST",
                        Instant.parse("2026-06-12T01:00:00Z"),
                        "silent"
                ));

        assertThat(transition).isPresent();
        assertThat(transition.get().from()).isEqualTo(RiskLevel.SAFE);
        assertThat(transition.get().to()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(transition.get().reason()).isEqualTo(TransitionReason.TELEMETRY_LOST);
    }

    @Test
    void telemetryLostDoesNotReemitWhenAlreadyCritical() {
        var transition = handler.handle(
                new RiskState("container-lost", RiskLevel.CRITICAL, "p1", Instant.EPOCH),
                new DeviceAlert(
                        "alert-2",
                        "device-1",
                        "container-lost",
                        "TELEMETRY_LOST",
                        Instant.parse("2026-06-12T01:00:00Z"),
                        "silent"
                ));

        assertThat(transition).isEmpty();
    }
}
