package com.cco.notification.messaging.in;

import com.cco.events.device.DeviceAlert;
import com.cco.notification.domain.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class DeviceAlertConsumer {

    private final NotificationService notificationService;

    public DeviceAlertConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(
            id = "deviceAlertConsumer",
            topics = "${cco.kafka.topics.device-alerts}",
            containerFactory = "deviceAlertKafkaListenerContainerFactory"
    )
    public void consume(DeviceAlert alert) {
        notificationService.processDeviceAlert(alert);
    }
}
