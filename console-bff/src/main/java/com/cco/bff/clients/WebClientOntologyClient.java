package com.cco.bff.clients;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Instant;
import reactor.core.publisher.Mono;

@Component
public class WebClientOntologyClient implements OntologyClient {

    private final WebClient ontologyWebClient;
    private final ObjectMapper objectMapper;

    public WebClientOntologyClient(@Qualifier("ontologyWebClient") WebClient ontologyWebClient, ObjectMapper objectMapper) {
        this.ontologyWebClient = ontologyWebClient;
        this.objectMapper = objectMapper;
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

    @Override
    public JsonNode v3ShipmentContext(String shipmentId) {
        return getV3Domain("/v3/domain/shipments/{shipmentId}/context", shipmentId);
    }

    @Override
    public JsonNode v3CustomerImpact(String customerId) {
        return getV3Domain("/v3/domain/customers/{customerId}/impact", customerId);
    }

    @Override
    public JsonNode v3IncidentTimeline(String incidentId) {
        return getV3Domain("/v3/domain/incidents/{incidentId}/timeline", incidentId);
    }

    @Override
    public JsonNode v3ReplayLinkedIncidentContext(String replayRunId) {
        return getV3Domain("/v3/domain/replay-runs/{replayRunId}/incident-context", replayRunId);
    }

    @Override
    public JsonNode v3DigitalTwinShipment(String shipmentId) {
        return getV3Domain("/v3/digital-twin/shipments/{shipmentId}", shipmentId);
    }

    @Override
    public JsonNode v3DigitalTwinShipmentTimeline(String shipmentId) {
        return getV3Domain("/v3/digital-twin/shipments/{shipmentId}/timeline", shipmentId);
    }

    @Override
    public JsonNode v3DigitalTwinLane(String laneId) {
        return getV3Domain("/v3/digital-twin/lanes/{laneId}", laneId);
    }

    @Override
    public JsonNode v3DigitalTwinReplaySnapshot(String replaySnapshotId) {
        return getV3Domain("/v3/digital-twin/replay-snapshots/{replaySnapshotId}", replaySnapshotId);
    }

    private JsonNode getV3Domain(String path, String id) {
        return ontologyWebClient.get()
                .uri(path, id)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), this::toOntologyException)
                .bodyToMono(JsonNode.class)
                .block();
    }

    private Mono<Throwable> toOntologyException(ClientResponse response) {
        return response.bodyToMono(JsonNode.class)
                .defaultIfEmpty(objectMapper.createObjectNode())
                .map(body -> new OntologyServiceException(response.statusCode(), body));
    }
}
