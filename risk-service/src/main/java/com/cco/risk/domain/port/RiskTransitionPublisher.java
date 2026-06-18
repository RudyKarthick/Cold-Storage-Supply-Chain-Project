package com.cco.risk.domain.port;

import com.cco.risk.domain.model.RiskTransition;

public interface RiskTransitionPublisher {
    void publish(RiskTransition transition);
}
