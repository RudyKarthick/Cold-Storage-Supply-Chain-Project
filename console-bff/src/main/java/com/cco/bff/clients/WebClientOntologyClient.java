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

    @Override
    public JsonNode customerPriority(String customerId) {
        return ontologyWebClient.get()
                .uri("/business-rules/customers/{customerId}/priority", customerId)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
    }

    @Override
    public JsonNode customerSlaPolicy(String customerId) {
        return ontologyWebClient.get()
                .uri("/business-rules/customers/{customerId}/sla-policy", customerId)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
    }

    @Override
    public JsonNode slaPolicy(String policyId) {
        return ontologyWebClient.get()
                .uri("/business-rules/sla-policies/{policyId}", policyId)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
    }

    @Override
    public JsonNode lane(String laneId) {
        return ontologyWebClient.get()
                .uri("/business-rules/lanes/{laneId}", laneId)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
    }

    @Override
    public JsonNode facility(String facilityId) {
        return ontologyWebClient.get()
                .uri("/business-rules/facilities/{facilityId}", facilityId)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
    }

    @Override
    public JsonNode warehouse(String warehouseId) {
        return ontologyWebClient.get()
                .uri("/business-rules/warehouses/{warehouseId}", warehouseId)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
    }
}
