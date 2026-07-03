package com.cco.bff.api;

import com.cco.bff.clients.AgentClient;
import com.cco.bff.clients.AgentServiceException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bff/v3/decision-intelligence")
public class V3RecommendationController {

    private final AgentClient agentClient;
    private final ObjectMapper objectMapper;

    public V3RecommendationController(AgentClient agentClient, ObjectMapper objectMapper) {
        this.agentClient = agentClient;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/recommendations")
    public ResponseEntity<JsonNode> recommendations(@RequestBody JsonNode request) {
        try {
            return ResponseEntity.ok(agentClient.v3Recommendations(request));
        } catch (AgentServiceException ex) {
            return ResponseEntity.status(ex.statusCode()).body(ex.body());
        } catch (RuntimeException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(unavailableResponse());
        }
    }

    private JsonNode unavailableResponse() {
        ObjectNode response = objectMapper.createObjectNode()
                .put("error", "agent_unavailable")
                .put("message", "Agent service V3 advisory recommendations are unavailable.")
                .put("advisoryOnly", true)
                .put("executable", false)
                .put("warning", "V3 recommendations are advisory only and do not trigger live actions.");
        response.set("recommendations", objectMapper.createArrayNode());
        response.set("metadata", objectMapper.createObjectNode()
                .put("runtimeDecisionBehaviorChanged", false)
                .put("actionsExecuted", false)
                .put("decisionMutation", false)
                .put("llmUsed", false));
        return response;
    }
}
