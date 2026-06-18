package com.cco.risk.messaging.in;

import com.cco.risk.domain.model.DeviceAlert;
import com.cco.risk.domain.service.RiskService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class DeviceAlertConsumer {

    private final RiskService riskService;

    public DeviceAlertConsumer(RiskService riskService) {
        this.riskService = riskService;
    }

    @KafkaListener(
            id = "deviceAlertConsumer",
            topics = "${cco.kafka.topics.device-alerts}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "deviceAlertKafkaListenerContainerFactory"
    )
    public void consume(DeviceAlert alert) {
        riskService.processAlert(alert);
    }
}
