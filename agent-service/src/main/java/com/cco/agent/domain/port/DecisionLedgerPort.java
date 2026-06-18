package com.cco.agent.domain.port;

import com.cco.agent.domain.model.AgentDecision;

public interface DecisionLedgerPort {
    AgentDecision save(AgentDecision decision);
}
