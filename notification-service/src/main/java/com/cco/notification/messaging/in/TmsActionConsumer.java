package com.cco.notification.messaging.in;

import com.cco.notification.domain.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class TmsActionConsumer {

    private final NotificationService notificationService;

    public TmsActionConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(
            id = "tmsActionConsumer",
            topics = "${cco.kafka.topics.tms-actions-executed}",
            containerFactory = "tmsActionKafkaListenerContainerFactory"
    )
    public void consume(TmsActionExecuted action) {
        notificationService.processTmsAction(action);
    }
}
