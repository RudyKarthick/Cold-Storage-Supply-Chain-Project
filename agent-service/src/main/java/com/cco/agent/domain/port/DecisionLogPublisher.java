package com.cco.agent.domain.port;

import com.cco.agent.domain.model.AgentDecision;

public interface DecisionLogPublisher {
    void publish(AgentDecision decision);
}
