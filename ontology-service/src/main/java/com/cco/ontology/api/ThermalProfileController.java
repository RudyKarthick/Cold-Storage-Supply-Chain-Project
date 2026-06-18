package com.cco.ontology.api;

import com.cco.ontology.api.dto.ThermalProfileView;
import com.cco.ontology.domain.service.OntologyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/**
 * Exposes per-batch thermal profiles, including mixed-load tightest-tolerance resolution.
 *
 * <p>SRS: FR-ONT-03 (thermal profiles config-driven), FR-ONT-04 (mixed-load tightest tolerance),
 * FR-ONT-05 (sensor placement), NFR-MAINT-01 (thresholds never hardcoded).
 *
 * <p>TODO FR-ONT-03: wire OntologyService.getThermalProfile(batchId)
 * <p>TODO FR-ONT-04: wire OntologyService.resolveTightestTolerance(containerId, asOf)
 */
@RestController
@RequestMapping("/batches")
public class ThermalProfileController {

    private final OntologyService ontologyService;

    public ThermalProfileController(OntologyService ontologyService) {
        this.ontologyService = ontologyService;
    }

    /**
     * Returns the thermal profile for a specific perishable batch.
     *
     * <p>GET /batches/{id}/thermal-profile
     */
    @GetMapping("/{batchId}/thermal-profile")
    public ResponseEntity<ThermalProfileView> getThermalProfile(@PathVariable String batchId) {
        return ontologyService.getThermalProfile(batchId)
                .map(ThermalProfileController::toView)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * For a container carrying multiple batches, returns the tightest (most restrictive) profile.
     *
     * <p>GET /containers/{id}/tightest-profile
     */
    @GetMapping("/containers/{containerId}/tightest-profile")
    public ResponseEntity<ThermalProfileView> getTightestProfile(@PathVariable String containerId,
                                                                 @RequestParam Instant asOf) {
        return ontologyService.resolveTightestTolerance(containerId, asOf)
                .map(ThermalProfileController::toView)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private static ThermalProfileView toView(com.cco.ontology.domain.model.ThermalProfile profile) {
        return new ThermalProfileView(
                profile.commodityClass().name(),
                profile.idealTempCelsius(),
                profile.minTempCelsius(),
                profile.maxTempCelsius(),
                profile.baselineShelfLifeHours()
        );
    }
}
