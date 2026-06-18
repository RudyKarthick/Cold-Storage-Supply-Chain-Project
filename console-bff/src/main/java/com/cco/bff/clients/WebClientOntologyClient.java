package com.cco.bff.clients;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Instant;

@Component
public class WebClientOntologyClient implements OntologyClient {

    private final WebClient ontologyWebClient;

    public WebClientOntologyClient(@Qualifier("ontologyWebClient") WebClient ontologyWebClient) {
        this.ontologyWebClient = ontologyWebClient;
    }

    @Override
    public JsonNode graph(String containerId) {
        return ontologyWebClient.get()
                .uri("/containers/{containerId}/as-of/{asOf}", containerId, Instant.now().toString())
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
    }
}
