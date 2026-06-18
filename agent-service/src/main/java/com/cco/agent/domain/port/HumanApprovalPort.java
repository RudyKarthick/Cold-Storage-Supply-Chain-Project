package com.cco.agent.domain.port;

import com.cco.agent.domain.model.AgentDecision;

import java.util.List;

public interface HumanApprovalPort {
    void raiseApprovalRequest(AgentDecision decision);

    List<AgentDecision> pendingApprovals();

    boolean approve(String decisionId);

    boolean reject(String decisionId);
}
