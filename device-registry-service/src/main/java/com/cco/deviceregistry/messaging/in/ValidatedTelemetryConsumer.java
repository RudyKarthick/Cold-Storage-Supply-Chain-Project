package com.cco.deviceregistry.messaging.in;

import com.cco.deviceregistry.domain.service.DeviceFaultService;
import com.cco.deviceregistry.domain.service.DeviceRegistryService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ValidatedTelemetryConsumer {

    private final DeviceRegistryService deviceRegistryService;
    private final DeviceFaultService deviceFaultService;

    public ValidatedTelemetryConsumer(DeviceRegistryService deviceRegistryService,
                                      DeviceFaultService deviceFaultService) {
        this.deviceRegistryService = deviceRegistryService;
        this.deviceFaultService = deviceFaultService;
    }

    @KafkaListener(id = "validatedTelemetryConsumer",
            topics = "${cco.kafka.topics.validated}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void consume(Map<String, Object> telemetry) {
        deviceFaultService.evaluateTelemetry(telemetry);
        deviceRegistryService.observeValidatedTelemetry(telemetry);
    }
}
