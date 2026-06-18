package com.cco.bff.clients;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class WebClientRiskClient implements RiskClient {

    private final WebClient riskWebClient;

    public WebClientRiskClient(@Qualifier("riskWebClient") WebClient riskWebClient) {
        this.riskWebClient = riskWebClient;
    }

    @Override
    public JsonNode currentRisk(String containerId) {
        return riskWebClient.get()
                .uri("/risk/{containerId}", containerId)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
    }
}
