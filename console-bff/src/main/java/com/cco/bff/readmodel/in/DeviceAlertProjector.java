package com.cco.bff.readmodel.in;

import com.cco.bff.readmodel.FleetReadModelStore;
import com.cco.events.device.DeviceAlert;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "cco.bff.kafka", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DeviceAlertProjector {

    private final FleetReadModelStore store;

    public DeviceAlertProjector(FleetReadModelStore store) {
        this.store = store;
    }

    @KafkaListener(
            id = "bffDeviceAlertProjector",
            topics = "${cco.bff.topics.device-alerts}",
            containerFactory = "deviceAlertKafkaListenerContainerFactory"
    )
    public void consume(DeviceAlert alert) {
        store.apply(alert);
    }
}
