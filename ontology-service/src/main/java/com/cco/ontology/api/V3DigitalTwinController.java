package com.cco.ontology.api;

import com.cco.ontology.api.dto.V3DigitalTwinErrorResponse;
import com.cco.ontology.api.dto.V3DigitalTwinResponse;
import com.cco.ontology.api.dto.V3DigitalTwinResponseMetadata;
import com.cco.ontology.domain.service.V3DigitalTwinService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v3/digital-twin")
public class V3DigitalTwinController {
    private final V3DigitalTwinService service;

    public V3DigitalTwinController(V3DigitalTwinService service) {
        this.service = service;
    }

    @GetMapping("/shipments/{shipmentId}")
    public ResponseEntity<?> shipmentTwin(@PathVariable String shipmentId) {
        if (!service.available()) {
            return unavailable();
        }
        return service.getShipmentTwin(shipmentId)
                .<ResponseEntity<?>>map(data -> ResponseEntity.ok(new V3DigitalTwinResponse(metadata(), data)))
                .orElseGet(() -> notFound("shipment_twin_not_found",
                        "No V3 digital twin fixture shipment found for id " + shipmentId));
    }

    @GetMapping("/shipments/{shipmentId}/timeline")
    public ResponseEntity<?> shipmentTimeline(@PathVariable String shipmentId) {
        if (!service.available()) {
            return unavailable();
        }
        return service.getShipmentTimeline(shipmentId)
                .<ResponseEntity<?>>map(data -> ResponseEntity.ok(new V3DigitalTwinResponse(metadata(), data)))
                .orElseGet(() -> notFound("shipment_timeline_not_found",
                        "No V3 digital twin fixture timeline found for shipment id " + shipmentId));
    }

    @GetMapping("/lanes/{laneId}")
    public ResponseEntity<?> laneTwin(@PathVariable String laneId) {
        if (!service.available()) {
            return unavailable();
        }
        return service.getLaneTwin(laneId)
                .<ResponseEntity<?>>map(data -> ResponseEntity.ok(new V3DigitalTwinResponse(metadata(), data)))
                .orElseGet(() -> notFound("lane_twin_not_found",
                        "No V3 digital twin fixture lane found for id " + laneId));
    }

    @GetMapping("/replay-snapshots/{replaySnapshotId}")
    public ResponseEntity<?> replaySnapshot(@PathVariable String replaySnapshotId) {
        if (!service.available()) {
            return unavailable();
        }
        return service.getReplaySnapshot(replaySnapshotId)
                .<ResponseEntity<?>>map(data -> ResponseEntity.ok(new V3DigitalTwinResponse(metadata(), data)))
                .orElseGet(() -> notFound("replay_snapshot_not_found",
                        "No V3 digital twin fixture replay snapshot found for id " + replaySnapshotId));
    }

    private ResponseEntity<V3DigitalTwinErrorResponse> unavailable() {
        String message = service.loadError() == null
                ? "V3 fixture-backed digital twin graph is unavailable."
                : service.loadError();
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new V3DigitalTwinErrorResponse("digital_twin_unavailable", message, metadata()));
    }

    private ResponseEntity<V3DigitalTwinErrorResponse> notFound(String error, String message) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new V3DigitalTwinErrorResponse(error, message, metadata()));
    }

    private V3DigitalTwinResponseMetadata metadata() {
        return V3DigitalTwinResponseMetadata.fixtureBackedReferenceData();
    }
}
