package com.cco.bff.api;

import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.KillSwitchRequest;
import com.cco.bff.clients.AgentClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import static org.assertj.core.api.Assertions.assertThat;

class AgentControllerTest {

    private final CapturingAgentClient agentClient = new CapturingAgentClient();
    private final AgentController controller = new AgentController(agentClient);

    @Test
    void decisionsPassesQueryParamsToAgentClient() {
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("containerId", "container-1");
        params.add("outcome", "PROPOSE");
        params.add("page", "0");
        params.add("size", "10");

        JsonNode response = controller.decisions(params);

        assertThat(response.path("totalItems").asInt()).isEqualTo(1);
        assertThat(agentClient.queryParams).isEqualTo(params);
    }

    private static class CapturingAgentClient implements AgentClient {
        private final ObjectMapper objectMapper = new ObjectMapper();
        private MultiValueMap<String, String> queryParams;

        @Override
        public AgentStatusView status() {
            return new AgentStatusView(false, java.util.List.of());
        }

        @Override
        public JsonNode decisions(MultiValueMap<String, String> queryParams) {
            this.queryParams = queryParams;
            return objectMapper.createObjectNode().put("totalItems", 1);
        }

        @Override
        public Object setKillSwitch(KillSwitchRequest request) {
            return null;
        }

        @Override
        public Object approve(String decisionId) {
            return null;
        }

        @Override
        public Object reject(String decisionId) {
            return null;
        }
    }
}
