package com.cco.bff.clients;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class WebClientKnowledgeClient implements KnowledgeClient {

    private final WebClient knowledgeWebClient;

    public WebClientKnowledgeClient(@Qualifier("knowledgeWebClient") WebClient knowledgeWebClient) {
        this.knowledgeWebClient = knowledgeWebClient;
    }

    @Override
    public JsonNode ask(JsonNode request) {
        return knowledgeWebClient.post()
                .uri("/ask")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
    }
}
