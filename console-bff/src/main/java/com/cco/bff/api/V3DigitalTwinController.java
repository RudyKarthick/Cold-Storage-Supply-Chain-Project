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
@RequestMapping("/api/bff/v3/digital-twin")
public class V3DigitalTwinController {
    private final OntologyClient ontologyClient;
    private final ObjectMapper objectMapper;

    public V3DigitalTwinController(OntologyClient ontologyClient, ObjectMapper objectMapper) {
        this.ontologyClient = ontologyClient;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/shipments/{shipmentId}")
    public ResponseEntity<JsonNode> shipmentTwin(@PathVariable String shipmentId) {
        return proxy(() -> ontologyClient.v3DigitalTwinShipment(shipmentId));
    }

    @GetMapping("/shipments/{shipmentId}/timeline")
    public ResponseEntity<JsonNode> shipmentTimeline(@PathVariable String shipmentId) {
        return proxy(() -> ontologyClient.v3DigitalTwinShipmentTimeline(shipmentId));
    }

    @GetMapping("/lanes/{laneId}")
    public ResponseEntity<JsonNode> laneTwin(@PathVariable String laneId) {
        return proxy(() -> ontologyClient.v3DigitalTwinLane(laneId));
    }

    @GetMapping("/replay-snapshots/{replaySnapshotId}")
    public ResponseEntity<JsonNode> replaySnapshot(@PathVariable String replaySnapshotId) {
        return proxy(() -> ontologyClient.v3DigitalTwinReplaySnapshot(replaySnapshotId));
    }

    private ResponseEntity<JsonNode> proxy(V3DigitalTwinLookup lookup) {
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
                .put("source", "docs/fixtures/v3/digital-twin")
                .put("productionData", false)
                .put("warning", "V3 digital twin context is fixture-backed reference data only.");
        return objectMapper.createObjectNode()
                .put("error", "ontology_unavailable")
                .put("message", "Ontology service V3 digital twin context is unavailable.")
                .set("metadata", metadata);
    }

    @FunctionalInterface
    private interface V3DigitalTwinLookup {
        JsonNode get();
    }
}
