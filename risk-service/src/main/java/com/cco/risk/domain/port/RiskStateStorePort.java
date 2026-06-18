package com.cco.risk.domain.port;

import com.cco.risk.domain.model.RiskState;
import com.cco.risk.domain.model.RiskTransition;

import java.util.Optional;

public interface RiskStateStorePort {
    Optional<RiskState> findByContainerId(String containerId);

    void save(RiskState state);

    void saveTransition(RiskTransition transition);
}
