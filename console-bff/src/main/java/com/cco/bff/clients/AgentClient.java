package com.cco.bff.clients;

import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.KillSwitchRequest;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.util.MultiValueMap;

public interface AgentClient {
    AgentStatusView status();

    JsonNode decisions(MultiValueMap<String, String> queryParams);

    Object setKillSwitch(KillSwitchRequest request);

    Object approve(String decisionId);

    Object reject(String decisionId);
}
