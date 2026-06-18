package com.cco.notification.messaging.in;

import com.cco.events.risk.RiskStateTransition;
import com.cco.notification.domain.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class RiskStateConsumer {

    private final NotificationService notificationService;

    public RiskStateConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(
            id = "riskStateConsumer",
            topics = "${cco.kafka.topics.risk-state}",
            containerFactory = "riskStateKafkaListenerContainerFactory"
    )
    public void consume(RiskStateTransition transition) {
        notificationService.processRiskTransition(transition);
    }
}
