package com.cco.bff.api;

import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.KillSwitchRequest;
import com.cco.bff.clients.AgentClient;
import com.cco.bff.clients.AgentServiceException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.MultiValueMap;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class V3RecommendationControllerTest {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final FakeAgentClient agentClient = new FakeAgentClient(objectMapper);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new V3RecommendationController(agentClient, objectMapper))
                .build();
    }

    @Test
    void proxySuccessPreservesAdvisoryWarnings() throws Exception {
        mockMvc.perform(post("/api/bff/v3/decision-intelligence/recommendations")
                        .contentType("application/json")
                        .content("{\"contextId\":\"ctx\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.advisoryOnly").value(true))
                .andExpect(jsonPath("$.executable").value(false))
                .andExpect(jsonPath("$.recommendations[0].optionId").value("notify-operator"))
                .andExpect(jsonPath("$.recommendations[0].executable").value(false))
                .andExpect(jsonPath("$.metadata.actionsExecuted").value(false))
                .andExpect(jsonPath("$.metadata.auditSeparationPreserved").value(true))
                .andExpect(jsonPath("$.warning").value("V3 recommendations are advisory only and do not trigger live actions."));
    }

    @Test
    void agentServiceErrorIsForwardedCleanly() throws Exception {
        agentClient.badRequest = true;

        mockMvc.perform(post("/api/bff/v3/decision-intelligence/recommendations")
                        .contentType("application/json")
                        .content("[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_recommendation_request"))
                .andExpect(jsonPath("$.executable").value(false));
    }

    @Test
    void agentUnavailableReturnsCleanUnavailableResponse() throws Exception {
        agentClient.unavailable = true;

        mockMvc.perform(post("/api/bff/v3/decision-intelligence/recommendations")
                        .contentType("application/json")
                        .content("{\"contextId\":\"ctx\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("agent_unavailable"))
                .andExpect(jsonPath("$.advisoryOnly").value(true))
                .andExpect(jsonPath("$.executable").value(false))
                .andExpect(jsonPath("$.recommendations").isArray())
                .andExpect(jsonPath("$.metadata.actionsExecuted").value(false));
    }

    private static final class FakeAgentClient implements AgentClient {
        private final ObjectMapper objectMapper;
        private boolean unavailable;
        private boolean badRequest;

        private FakeAgentClient(ObjectMapper objectMapper) {
            this.objectMapper = objectMapper;
        }

        @Override
        public AgentStatusView status() {
            return new AgentStatusView(false, List.of());
        }

        @Override
        public JsonNode decisions(MultiValueMap<String, String> queryParams) {
            return objectMapper.createObjectNode();
        }

        @Override
        public Object setKillSwitch(KillSwitchRequest request) {
            return objectMapper.createObjectNode();
        }

        @Override
        public Object approve(String decisionId) {
            return objectMapper.createObjectNode();
        }

        @Override
        public Object reject(String decisionId) {
            return objectMapper.createObjectNode();
        }

        @Override
        public JsonNode v3Recommendations(JsonNode request) {
            if (unavailable) {
                throw new IllegalStateException("agent unavailable");
            }
            if (badRequest) {
                ObjectNode body = objectMapper.createObjectNode()
                        .put("error", "invalid_recommendation_request")
                        .put("message", "bad request")
                        .put("advisoryOnly", true)
                        .put("executable", false);
                throw new AgentServiceException(HttpStatus.BAD_REQUEST, body);
            }
            ObjectNode recommendation = objectMapper.createObjectNode()
                    .put("optionId", "notify-operator")
                    .put("actionLabel", "Notify operator")
                    .put("advisoryOnly", true)
                    .put("executable", false)
                    .put("requiresHumanApproval", true)
                    .put("guardrailStatus", "ALLOWED")
                    .put("explanation", "Advisory ranking only; no action will be executed.");
            recommendation.set("ranking", objectMapper.createObjectNode()
                    .put("score", 92.0)
                    .put("rank", 1)
                    .put("confidence", 0.8)
                    .set("rankingFactors", objectMapper.createArrayNode().add("business policy sla-urgency")));
            recommendation.set("policyFactors", objectMapper.createArrayNode().add("business policy sla-urgency"));
            recommendation.set("costImpactEstimate", objectMapper.createObjectNode()
                    .put("operationalCost", "LOW")
                    .put("businessImpact", "HIGH"));
            ObjectNode response = objectMapper.createObjectNode()
                    .put("advisoryOnly", true)
                    .put("executable", false)
                    .put("warning", "V3 recommendations are advisory only and do not trigger live actions.");
            response.set("metadata", objectMapper.createObjectNode()
                    .put("actionsExecuted", false)
                    .put("decisionMutation", false)
                    .put("llmUsed", false)
                    .put("auditSeparationPreserved", true)
                    .put("auditRecordType", "ADVISORY_RECOMMENDATION_METADATA_ONLY"));
            response.set("recommendations", objectMapper.createArrayNode().add(recommendation));
            return response;
        }
    }
}
