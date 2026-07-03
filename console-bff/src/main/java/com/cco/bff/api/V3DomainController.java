package com.cco.bff.api;

import com.cco.bff.clients.OntologyClient;
import com.cco.bff.clients.OntologyServiceException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bff/v3/domain")
public class V3DomainController {
    private final OntologyClient ontologyClient;
    private final ObjectMapper objectMapper;

    public V3DomainController(OntologyClient ontologyClient, ObjectMapper objectMapper) {
        this.ontologyClient = ontologyClient;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/shipments/{shipmentId}/context")
    public ResponseEntity<JsonNode> shipmentContext(@PathVariable String shipmentId) {
        return proxy(() -> ontologyClient.v3ShipmentContext(shipmentId));
    }

    @GetMapping("/customers/{customerId}/impact")
    public ResponseEntity<JsonNode> customerImpact(@PathVariable String customerId) {
        return proxy(() -> ontologyClient.v3CustomerImpact(customerId));
    }

    @GetMapping("/incidents/{incidentId}/timeline")
    public ResponseEntity<JsonNode> incidentTimeline(@PathVariable String incidentId) {
        return proxy(() -> ontologyClient.v3IncidentTimeline(incidentId));
    }

    @GetMapping("/replay-runs/{replayRunId}/incident-context")
    public ResponseEntity<JsonNode> replayLinkedIncidentContext(@PathVariable String replayRunId) {
        return proxy(() -> ontologyClient.v3ReplayLinkedIncidentContext(replayRunId));
    }

    private ResponseEntity<JsonNode> proxy(V3DomainLookup lookup) {
        try {
            return ResponseEntity.ok(lookup.get());
        } catch (OntologyServiceException ex) {
            return ResponseEntity.status(ex.statusCode()).body(ex.body());
        } catch (RuntimeException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(unavailableResponse());
        }
    }

    private JsonNode unavailableResponse() {
        ObjectNode metadata = objectMapper.createObjectNode()
                .put("fixtureBacked", true)
                .put("source", "docs/fixtures/v3")
                .put("productionData", false)
                .put("warning", "V3 domain context is fixture-backed reference data only.");
        return objectMapper.createObjectNode()
                .put("error", "ontology_unavailable")
                .put("message", "Ontology service V3 domain context is unavailable.")
                .set("metadata", metadata);
    }

    @FunctionalInterface
    private interface V3DomainLookup {
        JsonNode get();
    }
}
