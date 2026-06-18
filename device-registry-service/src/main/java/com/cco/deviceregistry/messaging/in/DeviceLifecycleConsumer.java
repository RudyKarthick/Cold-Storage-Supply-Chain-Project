package com.cco.deviceregistry.messaging.in;

import com.cco.deviceregistry.domain.service.DeviceRegistryService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class DeviceLifecycleConsumer {

    private final DeviceRegistryService deviceRegistryService;

    public DeviceLifecycleConsumer(DeviceRegistryService deviceRegistryService) {
        this.deviceRegistryService = deviceRegistryService;
    }

    @KafkaListener(topics = "${cco.kafka.topics.lifecycle}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(Map<String, Object> lifecycleEvent) {
        // TODO DR-IDENT-01, SEC-IOT-01: maintain device identity and certificate lifecycle metadata.
        deviceRegistryService.observeLifecycleEvent(lifecycleEvent);
    }
}
