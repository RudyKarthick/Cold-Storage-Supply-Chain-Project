package com.cco.risk.domain.service;

import com.cco.risk.config.RiskProperties;
import com.cco.risk.domain.model.DeviceAlert;
import com.cco.risk.domain.model.RiskState;
import com.cco.risk.domain.model.RiskTransition;
import com.cco.risk.domain.model.RulPrediction;
import com.cco.risk.domain.port.BreachCounterPort;
import com.cco.risk.domain.port.IdempotencyPort;
import com.cco.risk.domain.port.RiskStateStorePort;
import com.cco.risk.domain.port.RiskTransitionPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class RiskService {

    private final RiskStateStorePort stateStore;
    private final BreachCounterPort counterStore;
    private final IdempotencyPort idempotencyPort;
    private final RiskTransitionPublisher publisher;
    private final RiskEvaluator evaluator;
    private final TelemetryLostHandler telemetryLostHandler;
    private final RiskProperties properties;

    public RiskService(RiskStateStorePort stateStore,
                       BreachCounterPort counterStore,
                       IdempotencyPort idempotencyPort,
                       RiskTransitionPublisher publisher,
                       RiskEvaluator evaluator,
                       TelemetryLostHandler telemetryLostHandler,
                       RiskProperties properties) {
        this.stateStore = stateStore;
        this.counterStore = counterStore;
        this.idempotencyPort = idempotencyPort;
        this.publisher = publisher;
        this.evaluator = evaluator;
        this.telemetryLostHandler = telemetryLostHandler;
        this.properties = properties;
    }

    @Transactional
    public Optional<RiskTransition> processPrediction(RulPrediction prediction) {
        if (idempotencyPort.seen(prediction.predictionId())) {
            return Optional.empty();
        }

        RiskState current = stateStore.findByContainerId(prediction.containerId())
                .orElseGet(() -> RiskState.initial(prediction.containerId()));
        var counters = counterStore.findByContainerId(prediction.containerId());

        Optional<RiskTransition> transition = evaluator.evaluate(current, prediction, counters, properties);
        counterStore.save(prediction.containerId(), counters);
        transition.ifPresent(value -> persistAndPublish(current, value));
        idempotencyPort.markSeen(prediction.predictionId());
        return transition;
    }

    @Transactional
    public Optional<RiskTransition> processAlert(DeviceAlert alert) {
        RiskState current = stateStore.findByContainerId(alert.containerId())
                .orElseGet(() -> RiskState.initial(alert.containerId()));
        Optional<RiskTransition> transition = telemetryLostHandler.handle(current, alert);
        transition.ifPresent(value -> persistAndPublish(current, value));
        return transition;
    }

    public Optional<RiskState> findState(String containerId) {
        return stateStore.findByContainerId(containerId);
    }

    private void persistAndPublish(RiskState current, RiskTransition transition) {
        stateStore.save(current.transitionTo(transition));
        stateStore.saveTransition(transition);
        publisher.publish(transition);
    }
}
