package com.cco.bff.clients;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class WebClientRulClient implements RulClient {

    private final WebClient rulWebClient;

    public WebClientRulClient(@Qualifier("rulWebClient") WebClient rulWebClient) {
        this.rulWebClient = rulWebClient;
    }

    @Override
    public JsonNode modelHealth() {
        return rulWebClient.get().uri("/model/health")
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
    }
}
