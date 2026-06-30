package com.cco.bff.clients;

import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.KillSwitchRequest;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class WebClientAgentClient implements AgentClient {

    private final WebClient agentWebClient;

    public WebClientAgentClient(@Qualifier("agentWebClient") WebClient agentWebClient) {
        this.agentWebClient = agentWebClient;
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
}
