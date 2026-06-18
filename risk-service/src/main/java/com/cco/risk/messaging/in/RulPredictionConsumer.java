package com.cco.risk.messaging.in;

import com.cco.risk.domain.model.RulPrediction;
import com.cco.risk.domain.service.RiskService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class RulPredictionConsumer {

    private final RiskService riskService;

    public RulPredictionConsumer(RiskService riskService) {
        this.riskService = riskService;
    }

    @KafkaListener(
            id = "rulPredictionConsumer",
            topics = "${cco.kafka.topics.rul-predictions}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "rulPredictionKafkaListenerContainerFactory"
    )
    public void consume(RulPrediction prediction) {
        riskService.processPrediction(prediction);
    }
}
