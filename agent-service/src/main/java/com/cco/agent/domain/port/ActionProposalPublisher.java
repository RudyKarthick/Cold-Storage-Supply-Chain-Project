package com.cco.agent.domain.port;

import com.cco.agent.domain.model.ProposedAction;

public interface ActionProposalPublisher {
    void publish(ProposedAction proposedAction);
}
