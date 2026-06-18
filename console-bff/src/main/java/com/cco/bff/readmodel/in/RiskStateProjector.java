package com.cco.bff.readmodel.in;

import com.cco.bff.readmodel.FleetReadModelStore;
import com.cco.events.risk.RiskStateTransition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "cco.bff.kafka", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RiskStateProjector {

    private final FleetReadModelStore store;

    public RiskStateProjector(FleetReadModelStore store) {
        this.store = store;
    }

    @KafkaListener(
            id = "bffRiskStateProjector",
            topics = "${cco.bff.topics.risk-state}",
            containerFactory = "riskStateKafkaListenerContainerFactory"
    )
    public void consume(RiskStateTransition transition) {
        store.apply(transition);
    }
}
