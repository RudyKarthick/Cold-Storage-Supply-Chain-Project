package com.cco.bff.clients;

import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.KillSwitchRequest;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.util.MultiValueMap;

public interface AgentClient {
    AgentStatusView status();

    JsonNode decisions(MultiValueMap<String, String> queryParams);

    default JsonNode v3Recommendations(JsonNode request) {
        throw new UnsupportedOperationException("V3 recommendations are not implemented by this agent client");
    }

    Object setKillSwitch(KillSwitchRequest request);

    Object approve(String decisionId);

    Object reject(String decisionId);
}
