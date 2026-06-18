package com.cco.ontology.api;

import com.cco.ontology.api.dto.AsOfQuery;
import com.cco.ontology.api.dto.ContainerGraphView;
import com.cco.ontology.domain.service.OntologyService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/**
 * As-of graph queries for the supply-chain entity graph.
 *
 * <p>SRS: FR-ONT-01 (as-of resolution), FR-ONT-02 (reefer reuse), EC-BIZ-03 (mid-shipment reassignment).
 *
 * <p>TODO FR-ONT-01: wire OntologyService.resolveGraph(containerId, asOf)
 * <p>TODO FR-ONT-02: ensure returned graph reflects correct container-batch mapping at asOf
 * <p>TODO EC-BIZ-03: verify reassignment edge valid_from/valid_to selects the right snapshot
 */
@RestController
@RequestMapping("/containers")
public class OntologyController {

    private final OntologyService ontologyService;

    public OntologyController(OntologyService ontologyService) {
        this.ontologyService = ontologyService;
    }

    /**
     * Returns the full entity graph (container → sensors → batch → carrier) as it existed
     * at the requested timestamp. Uses bitemporal valid_from/valid_to to pick the correct edges.
     *
     * <p>GET /containers/{id}/as-of/{ts}
     */
    @GetMapping("/{containerId}/as-of/{asOf}")
    public ResponseEntity<ContainerGraphView> getGraphAsOf(
            @PathVariable String containerId,
            @PathVariable Instant asOf) {
        return ontologyService.resolveGraph(containerId, asOf)
                .map(OntologyController::toView)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * POST variant for clients that cannot encode Instant in a path segment.
     *
     * <p>POST /containers/graph-query
     */
    @PostMapping("/graph-query")
    public ResponseEntity<ContainerGraphView> queryGraph(@Valid @RequestBody AsOfQuery query) {
        return ontologyService.resolveGraph(query.containerId(), query.asOf())
                .map(OntologyController::toView)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private static ContainerGraphView toView(com.cco.ontology.domain.model.ResolvedGraph graph) {
        var sensors = graph.sensors().stream()
                .map(sensor -> new ContainerGraphView.SensorSummary(
                        sensor.sensorId(), sensor.placement().name()))
                .toList();
        var profile = new com.cco.ontology.api.dto.ThermalProfileView(
                graph.effectiveProfile().commodityClass().name(),
                graph.effectiveProfile().idealTempCelsius(),
                graph.effectiveProfile().minTempCelsius(),
                graph.effectiveProfile().maxTempCelsius(),
                graph.effectiveProfile().baselineShelfLifeHours());
        return new ContainerGraphView(
                graph.container().containerId(),
                graph.asOf(),
                sensors,
                new ContainerGraphView.BatchSummary(
                        graph.batch().batchId(), graph.batch().commodityClass().name(), profile),
                new ContainerGraphView.CarrierSummary(
                        graph.carrier().carrierId(), graph.carrier().name())
        );
    }
}
