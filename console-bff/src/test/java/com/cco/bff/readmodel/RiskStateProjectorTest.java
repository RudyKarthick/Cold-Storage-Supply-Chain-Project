package com.cco.bff.readmodel;

import com.cco.events.common.RiskLevel;
import com.cco.events.device.DeviceAlert;
import com.cco.events.risk.RiskStateTransition;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class RiskStateProjectorTest {

    @Test
    void riskTransitionUpdatesFleetReadModel() {
        FleetReadModelStore store = new FleetReadModelStore();
        Instant now = Instant.parse("2026-06-10T12:00:00Z");

        store.apply(new RiskStateTransition("transition-1", "CONT-1", RiskLevel.SAFE, RiskLevel.CRITICAL,
                RiskStateTransition.TransitionReason.RUL_BREACH, now, "prediction-1"));

        assertThat(store.find("CONT-1")).hasValueSatisfying(row -> {
            assertThat(row.riskLevel()).isEqualTo(RiskLevel.CRITICAL);
            assertThat(row.lastPredictionId()).isEqualTo("prediction-1");
            assertThat(row.riskUpdatedAt()).isEqualTo(now);
            assertThat(row.telemetryLost()).isFalse();
        });
    }

    @Test
    void telemetryLostDeviceAlertMarksLivenessWithoutLosingRiskState() {
        FleetReadModelStore store = new FleetReadModelStore();
        Instant riskAt = Instant.parse("2026-06-10T12:00:00Z");
        Instant alertAt = riskAt.plusSeconds(60);
        store.apply(new RiskStateTransition("transition-1", "CONT-1", RiskLevel.SAFE, RiskLevel.WARNING,
                RiskStateTransition.TransitionReason.RUL_BREACH, riskAt, "prediction-1"));

        store.apply(new DeviceAlert("alert-1", "device-1", "CONT-1",
                DeviceAlert.AlertType.TELEMETRY_LOST, alertAt, Map.of(), "silent"));

        assertThat(store.find("CONT-1")).hasValueSatisfying(row -> {
            assertThat(row.riskLevel()).isEqualTo(RiskLevel.WARNING);
            assertThat(row.telemetryLost()).isTrue();
            assertThat(row.latestAlertType()).isEqualTo(DeviceAlert.AlertType.TELEMETRY_LOST);
            assertThat(row.latestAlertAt()).isEqualTo(alertAt);
        });
    }

    @Test
    void fleetIncludesRiskStateSnapshotWhenKafkaProjectionIsEmpty() {
        FleetReadModelStore store = new FleetReadModelStore(new StaticSnapshotReader(List.of(
                new FleetReadModel("CONT-9", RiskLevel.CRITICAL, "prediction-9",
                        Instant.parse("2026-06-10T12:00:00Z"), false, null, null, 25.7617, -80.1918)
        )));

        assertThat(store.all()).singleElement().satisfies(row -> {
            assertThat(row.containerId()).isEqualTo("CONT-9");
            assertThat(row.riskLevel()).isEqualTo(RiskLevel.CRITICAL);
            assertThat(row.latitude()).isEqualTo(25.7617);
            assertThat(row.longitude()).isEqualTo(-80.1918);
        });
        assertThat(store.find("CONT-9")).hasValueSatisfying(row ->
                assertThat(row.riskLevel()).isEqualTo(RiskLevel.CRITICAL));
    }

    @Test
    void liveAlertProjectionMergesWithRiskStateSnapshot() {
        Instant riskAt = Instant.parse("2026-06-10T12:00:00Z");
        Instant alertAt = riskAt.plusSeconds(60);
        FleetReadModelStore store = new FleetReadModelStore(new StaticSnapshotReader(List.of(
                new FleetReadModel("CONT-9", RiskLevel.WARNING, "prediction-9", riskAt, false, null, null,
                        25.7617, -80.1918)
        )));

        store.apply(new DeviceAlert("alert-1", "device-1", "CONT-9",
                DeviceAlert.AlertType.TELEMETRY_LOST, alertAt, Map.of(), "silent"));

        assertThat(store.find("CONT-9")).hasValueSatisfying(row -> {
            assertThat(row.riskLevel()).isEqualTo(RiskLevel.WARNING);
            assertThat(row.telemetryLost()).isTrue();
            assertThat(row.latestAlertType()).isEqualTo(DeviceAlert.AlertType.TELEMETRY_LOST);
            assertThat(row.latitude()).isEqualTo(25.7617);
            assertThat(row.longitude()).isEqualTo(-80.1918);
        });
    }

    private record StaticSnapshotReader(List<FleetReadModel> rows) implements RiskStateSnapshotReader {
        @Override
        public List<FleetReadModel> all() {
            return rows;
        }

        @Override
        public Optional<FleetReadModel> find(String containerId) {
            return rows.stream()
                    .filter(row -> row.containerId().equals(containerId))
                    .findFirst();
        }
    }
}
