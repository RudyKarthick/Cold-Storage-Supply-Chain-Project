package com.cco.deviceregistry.domain.service;

import com.cco.deviceregistry.config.DeviceRegistryProperties;
import com.cco.deviceregistry.domain.model.AlertType;
import com.cco.deviceregistry.domain.model.DeviceAlert;
import com.cco.deviceregistry.domain.model.DeviceLiveness;
import com.cco.deviceregistry.domain.port.DeviceAlertPublisher;
import com.cco.deviceregistry.domain.port.DeviceShadowPort;
import com.cco.deviceregistry.domain.port.LivenessClockPort;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@Service
public class LivenessWatchdogService {

    private final DeviceShadowPort deviceShadowPort;
    private final DeviceAlertPublisher deviceAlertPublisher;
    private final LivenessClockPort livenessClockPort;
    private final DeviceRegistryProperties properties;
    private final MeterRegistry meterRegistry;

    public LivenessWatchdogService(DeviceShadowPort deviceShadowPort,
                                   DeviceAlertPublisher deviceAlertPublisher,
                                   LivenessClockPort livenessClockPort,
                                   DeviceRegistryProperties properties,
                                   MeterRegistry meterRegistry) {
        this.deviceShadowPort = deviceShadowPort;
        this.deviceAlertPublisher = deviceAlertPublisher;
        this.livenessClockPort = livenessClockPort;
        this.properties = properties;
        this.meterRegistry = meterRegistry;
    }

    public void runWatchdog() {
        var now = livenessClockPort.now();
        var timeout = Duration.ofMinutes(properties.getLivenessTimeoutMinutes());
        for (var shadow : deviceShadowPort.findAll()) {
            if (shadow.lastTelemetryAt() == null || shadow.telemetryLostAlerted()
                    || shadow.liveness() == DeviceLiveness.TELEMETRY_LOST) {
                continue;
            }
            Duration silence = Duration.between(shadow.lastTelemetryAt(), now);
            if (silence.compareTo(timeout) > 0) {
                deviceAlertPublisher.publish(new DeviceAlert(
                        UUID.randomUUID().toString(),
                        shadow.deviceId(),
                        shadow.containerId(),
                        AlertType.TELEMETRY_LOST,
                        now,
                        Map.of("silenceSeconds", silence.toSeconds())
                ));
                meterRegistry.counter("device.liveness.telemetry_lost").increment();
                deviceShadowPort.save(shadow.markTelemetryLost());
            }
        }
    }
}
