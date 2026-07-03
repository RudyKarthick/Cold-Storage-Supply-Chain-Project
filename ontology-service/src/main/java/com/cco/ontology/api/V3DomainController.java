package com.cco.ontology.api;

import com.cco.ontology.api.dto.V3CustomerImpactResponse;
import com.cco.ontology.api.dto.V3DomainErrorResponse;
import com.cco.ontology.api.dto.V3DomainResponseMetadata;
import com.cco.ontology.api.dto.V3IncidentTimelineResponse;
import com.cco.ontology.api.dto.V3ReplayLinkedIncidentContextResponse;
import com.cco.ontology.api.dto.V3ShipmentContextResponse;
import com.cco.ontology.domain.service.V3DomainGraphService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v3/domain")
public class V3DomainController {
    private final V3DomainGraphService graphService;

    public V3DomainController(V3DomainGraphService graphService) {
        this.graphService = graphService;
    }

    @GetMapping("/shipments/{shipmentId}/context")
    public ResponseEntity<?> shipmentContext(@PathVariable String shipmentId) {
        if (!graphService.available()) {
            return unavailable();
        }
        return graphService.getShipmentContext(shipmentId)
                .<ResponseEntity<?>>map(context -> ResponseEntity.ok(
                        new V3ShipmentContextResponse(metadata(), context)))
                .orElseGet(() -> notFound("shipment_not_found", "No V3 fixture shipment found for id " + shipmentId));
    }

    @GetMapping("/customers/{customerId}/impact")
    public ResponseEntity<?> customerImpact(@PathVariable String customerId) {
        if (!graphService.available()) {
            return unavailable();
        }
        return graphService.getCustomerImpact(customerId)
                .<ResponseEntity<?>>map(context -> ResponseEntity.ok(
                        new V3CustomerImpactResponse(metadata(), context)))
                .orElseGet(() -> notFound("customer_not_found", "No V3 fixture customer found for id " + customerId));
    }

    @GetMapping("/incidents/{incidentId}/timeline")
    public ResponseEntity<?> incidentTimeline(@PathVariable String incidentId) {
        if (!graphService.available()) {
            return unavailable();
        }
        return graphService.getIncidentTimeline(incidentId)
                .<ResponseEntity<?>>map(context -> ResponseEntity.ok(
                        new V3IncidentTimelineResponse(metadata(), context)))
                .orElseGet(() -> notFound("incident_not_found", "No V3 fixture incident found for id " + incidentId));
    }

    @GetMapping("/replay-runs/{replayRunId}/incident-context")
    public ResponseEntity<?> replayLinkedIncidentContext(@PathVariable String replayRunId) {
        if (!graphService.available()) {
            return unavailable();
        }
        return graphService.getReplayLinkedIncidentContext(replayRunId)
                .<ResponseEntity<?>>map(context -> ResponseEntity.ok(
                        new V3ReplayLinkedIncidentContextResponse(metadata(), context)))
                .orElseGet(() -> notFound("replay_run_not_found", "No V3 fixture replay run found for id " + replayRunId));
    }

    private ResponseEntity<V3DomainErrorResponse> unavailable() {
        String message = graphService.loadError() == null
                ? "V3 fixture-backed domain graph is unavailable."
                : graphService.loadError();
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new V3DomainErrorResponse("domain_graph_unavailable", message, metadata()));
    }

    private ResponseEntity<V3DomainErrorResponse> notFound(String error, String message) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new V3DomainErrorResponse(error, message, metadata()));
    }

    private V3DomainResponseMetadata metadata() {
        return V3DomainResponseMetadata.fixtureBackedReferenceData();
    }
}
