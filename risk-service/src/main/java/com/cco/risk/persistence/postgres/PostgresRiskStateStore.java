package com.cco.risk.persistence.postgres;

import com.cco.risk.domain.model.RiskState;
import com.cco.risk.domain.model.RiskTransition;
import com.cco.risk.domain.port.RiskStateStorePort;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class PostgresRiskStateStore implements RiskStateStorePort {

    private final RiskStateRepository stateRepository;
    private final RiskTransitionRepository transitionRepository;

    public PostgresRiskStateStore(RiskStateRepository stateRepository,
                                  RiskTransitionRepository transitionRepository) {
        this.stateRepository = stateRepository;
        this.transitionRepository = transitionRepository;
    }

    @Override
    public Optional<RiskState> findByContainerId(String containerId) {
        return stateRepository.findById(containerId)
                .map(entity -> new RiskState(
                        entity.getContainerId(),
                        entity.getLevel(),
                        entity.getLastPredictionId(),
                        entity.getUpdatedAt()
                ));
    }

    @Override
    public void save(RiskState state) {
        stateRepository.save(new RiskStateEntity(
                state.containerId(),
                state.level(),
                state.lastPredictionId(),
                state.updatedAt()
        ));
    }

    @Override
    public void saveTransition(RiskTransition transition) {
        transitionRepository.save(new RiskTransitionEntity(
                transition.transitionId(),
                transition.containerId(),
                transition.from(),
                transition.to(),
                transition.reason(),
                transition.occurredAt(),
                transition.predictionId()
        ));
    }
}
