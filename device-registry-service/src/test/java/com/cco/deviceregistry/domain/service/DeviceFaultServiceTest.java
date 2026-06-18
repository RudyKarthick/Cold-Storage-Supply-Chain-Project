package com.cco.deviceregistry.domain.service;

import com.cco.deviceregistry.config.DeviceRegistryProperties;
import com.cco.deviceregistry.domain.model.AlertType;
import com.cco.deviceregistry.domain.model.DeviceAlert;
import com.cco.deviceregistry.domain.model.DeviceShadow;
import com.cco.deviceregistry.domain.port.DeviceAlertPublisher;
import com.cco.deviceregistry.domain.port.DeviceShadowPort;
import com.cco.deviceregistry.support.DeviceFixtures;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DeviceFaultServiceTest {

    @Test
    void emitsLowBatteryBelowConfiguredThreshold() {
        var shadowPort = new InMemoryShadowPort();
        var alertPublisher = new CapturingAlertPublisher();
        var properties = new DeviceRegistryProperties();
        properties.setBatteryThreshold(3.4);
        var service = new DeviceFaultService(shadowPort, alertPublisher, properties, new SimpleMeterRegistry());

        service.evaluateTelemetry(DeviceFixtures.telemetry(
                "device-low", "container-1", "2026-06-11T10:00:00Z", 4.0, 80.0, 3.39));

        assertThat(alertPublisher.alerts)
                .singleElement()
                .satisfies(alert -> {
                    assertThat(alert.type()).isEqualTo(AlertType.LOW_BATTERY);
                    assertThat(alert.deviceId()).isEqualTo("device-low");
                });
    }

    @Test
    void emitsFrozenSensorOnlyAfterConfiguredWindow() {
        var shadowPort = new InMemoryShadowPort();
        var alertPublisher = new CapturingAlertPublisher();
        var properties = new DeviceRegistryProperties();
        properties.setFrozenSensorWindowSeconds(60);
        var service = new DeviceFaultService(shadowPort, alertPublisher, properties, new SimpleMeterRegistry());
        shadowPort.save(DeviceFixtures.shadow());

        service.evaluateTelemetry(DeviceFixtures.telemetry(
                "device-1", "container-1", "2026-06-11T10:00:59Z", 4.0, 80.0, 3.7));
        assertThat(alertPublisher.alerts).isEmpty();

        service.evaluateTelemetry(DeviceFixtures.telemetry(
                "device-1", "container-1", "2026-06-11T10:01:00Z", 4.0, 80.0, 3.7));

        assertThat(alertPublisher.alerts)
                .singleElement()
                .satisfies(alert -> assertThat(alert.type()).isEqualTo(AlertType.FROZEN_SENSOR));
        assertThat(shadowPort.findByDeviceId("device-1"))
                .get()
                .satisfies(shadow -> assertThat(shadow.frozenSensorAlerted()).isTrue());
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
