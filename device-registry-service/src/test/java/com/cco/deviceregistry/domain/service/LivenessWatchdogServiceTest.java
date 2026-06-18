package com.cco.deviceregistry.domain.service;

import com.cco.deviceregistry.config.DeviceRegistryProperties;
import com.cco.deviceregistry.domain.model.AlertType;
import com.cco.deviceregistry.domain.model.DeviceAlert;
import com.cco.deviceregistry.domain.model.DeviceShadow;
import com.cco.deviceregistry.domain.port.DeviceAlertPublisher;
import com.cco.deviceregistry.domain.port.DeviceShadowPort;
import com.cco.deviceregistry.domain.port.LivenessClockPort;
import com.cco.deviceregistry.support.DeviceFixtures;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class LivenessWatchdogServiceTest {

    @Test
    void emitsTelemetryLostOnceWhenDeviceIsSilentPastTimeout() {
        var shadowPort = new InMemoryShadowPort();
        var alertPublisher = new CapturingAlertPublisher();
        var clock = new MutableClock(Instant.parse("2026-06-11T10:06:00Z"));
        var properties = new DeviceRegistryProperties();
        properties.setLivenessTimeoutMinutes(5);
        var meterRegistry = new SimpleMeterRegistry();
        shadowPort.save(DeviceFixtures.shadow());

        var service = new LivenessWatchdogService(shadowPort, alertPublisher, clock, properties, meterRegistry);

        service.runWatchdog();
        service.runWatchdog();

        assertThat(alertPublisher.alerts)
                .singleElement()
                .satisfies(alert -> {
                    assertThat(alert.type()).isEqualTo(AlertType.TELEMETRY_LOST);
                    assertThat(alert.deviceId()).isEqualTo("device-1");
                });
        assertThat(shadowPort.findByDeviceId("device-1"))
                .get()
                .satisfies(shadow -> assertThat(shadow.telemetryLostAlerted()).isTrue());
        assertThat(meterRegistry.counter("device.liveness.telemetry_lost").count()).isEqualTo(1.0);
    }

    static class MutableClock implements LivenessClockPort {
        Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        @Override
        public Instant now() {
            return now;
        }
    }

    static class CapturingAlertPublisher implements DeviceAlertPublisher {
        List<DeviceAlert> alerts = new ArrayList<>();

        @Override
        public void publish(DeviceAlert alert) {
            alerts.add(alert);
        }
    }

    static class InMemoryShadowPort implements DeviceShadowPort {
        List<DeviceShadow> shadows = new ArrayList<>();

        @Override
        public Optional<DeviceShadow> findByDeviceId(String deviceId) {
            return shadows.stream().filter(shadow -> shadow.deviceId().equals(deviceId)).findFirst();
        }

        @Override
        public List<DeviceShadow> findAll() {
            return List.copyOf(shadows);
        }

        @Override
        public void save(DeviceShadow shadow) {
            shadows.removeIf(existing -> existing.deviceId().equals(shadow.deviceId()));
            shadows.add(shadow);
        }
    }
}
