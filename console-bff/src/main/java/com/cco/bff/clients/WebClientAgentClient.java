package com.cco.bff.clients;

import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.KillSwitchRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class WebClientAgentClient implements AgentClient {

    private final WebClient agentWebClient;
    private final ObjectMapper objectMapper;

    public WebClientAgentClient(@Qualifier("agentWebClient") WebClient agentWebClient, ObjectMapper objectMapper) {
        this.agentWebClient = agentWebClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public AgentStatusView status() {
        JsonNode killSwitch = agentWebClient.get().uri("/agent/kill-switch")
                .retrieve().bodyToMono(JsonNode.class).block();
        JsonNode approvals = agentWebClient.get().uri("/agent/approvals")
                .retrieve().bodyToMono(JsonNode.class).block();
        return new AgentStatusView(killSwitch != null && killSwitch.path("enabled").asBoolean(),
                approvals == null ? java.util.List.of() : java.util.List.of(approvals));
    }

    @Override
    public JsonNode decisions(MultiValueMap<String, String> queryParams) {
        return agentWebClient.get()
                .uri(builder -> builder.path("/agent/decisions").queryParams(queryParams).build())
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
    }

    @Override
    public JsonNode v3Recommendations(JsonNode request) {
        return agentWebClient.post()
                .uri("/v3/decision-intelligence/recommendations")
                .bodyValue(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(JsonNode.class)
                        .defaultIfEmpty(emptyErrorBody())
                        .map(body -> new AgentServiceException(response.statusCode(), body)))
                .bodyToMono(JsonNode.class)
                .block();
    }

    @Override
    public Object setKillSwitch(KillSwitchRequest request) {
        return agentWebClient.post().uri("/agent/kill-switch").bodyValue(request)
                .retrieve().bodyToMono(JsonNode.class).block();
    }

    @Override
    public Object approve(String decisionId) {
        return agentWebClient.post().uri("/agent/approvals/{decisionId}/approve", decisionId)
                .retrieve().bodyToMono(JsonNode.class).block();
    }

    @Override
    public Object reject(String decisionId) {
        return agentWebClient.post().uri("/agent/approvals/{decisionId}/reject", decisionId)
                .retrieve().bodyToMono(JsonNode.class).block();
    }

    private JsonNode emptyErrorBody() {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("error", "agent_service_error");
        body.put("message", "Agent service returned an error without a JSON body.");
        return body;
    }
}
