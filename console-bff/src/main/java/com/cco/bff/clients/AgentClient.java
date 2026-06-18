package com.cco.bff.clients;

import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.KillSwitchRequest;

public interface AgentClient {
    AgentStatusView status();

    Object setKillSwitch(KillSwitchRequest request);

    Object approve(String decisionId);

    Object reject(String decisionId);
}
