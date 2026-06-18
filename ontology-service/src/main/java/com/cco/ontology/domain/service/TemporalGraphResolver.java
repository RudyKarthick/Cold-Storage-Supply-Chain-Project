package com.cco.ontology.domain.service;

import com.cco.ontology.domain.model.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * PURE domain class — ZERO Spring, JPA, or Kafka imports allowed here.
 * Reconstructs the full entity graph for a container as it existed at a given timestamp.
 *
 * <p>This is the core of the ontology service and must be unit-testable
 * with plain in-memory lists — no Testcontainers required.
 *
 * <p>SRS requirements addressed:
 * <ul>
 *   <li>FR-ONT-01: as-of resolution using valid_from/valid_to on each edge
 *   <li>FR-ONT-02: reefer reuse — same container ID, different batch per shipment window
 *   <li>EC-BIZ-03: mid-shipment reassignment resolves correctly through closed/open edges
 * </ul>
 *
 * <p>TODO FR-ONT-01: implement resolve() — filter TemporalRelation.activeAt(asOf) for each edge type
 * <p>TODO FR-ONT-02: verify no two CONTAINER_BATCH edges are simultaneously active for same container
 * <p>TODO EC-BIZ-03: test with fixtures that close one CONTAINER_CARRIER edge and open another
 */
public class TemporalGraphResolver {

    private final List<TemporalRelation> relations;
    private final List<ReeferContainer> containers;
    private final List<Sensor> sensors;
    private final List<PerishableBatch> batches;
    private final List<Carrier> carriers;
    private final List<ThermalProfile> thermalProfiles;

    public TemporalGraphResolver(List<TemporalRelation> relations,
                                  List<ReeferContainer> containers,
                                  List<Sensor> sensors,
                                  List<PerishableBatch> batches,
                                  List<Carrier> carriers,
                                  List<ThermalProfile> thermalProfiles) {
        this.relations = relations;
        this.containers = containers;
        this.sensors = sensors;
        this.batches = batches;
        this.carriers = carriers;
        this.thermalProfiles = thermalProfiles;
    }

    /**
     * Returns the graph snapshot for {@code containerId} at {@code asOf}.
     *
     * <p>TODO FR-ONT-01: implement
     */
    public Optional<ResolvedGraph> resolve(String containerId, Instant asOf) {
        var container = containers.stream()
                .filter(c -> c.containerId().equals(containerId))
                .findFirst();
        if (container.isEmpty()) {
            return Optional.empty();
        }

        var batchEdge = firstActiveEdge(containerId, TemporalRelation.RelationType.CONTAINER_BATCH, asOf);
        var carrierEdge = firstActiveEdge(containerId, TemporalRelation.RelationType.CONTAINER_CARRIER, asOf);
        if (batchEdge.isEmpty() && carrierEdge.isEmpty()
                && activeEdgesAt(containerId, TemporalRelation.RelationType.CONTAINER_SENSOR, asOf).isEmpty()) {
            return Optional.empty();
        }

        var batch = batchEdge.flatMap(edge -> findBatch(edge.toId()));
        var carrier = carrierEdge.flatMap(edge -> findCarrier(edge.toId()));
        if (batch.isEmpty() || carrier.isEmpty()) {
            return Optional.empty();
        }

        var activeSensors = activeEdgesAt(containerId, TemporalRelation.RelationType.CONTAINER_SENSOR, asOf)
                .stream()
                .map(TemporalRelation::toId)
                .map(this::findSensor)
                .flatMap(Optional::stream)
                .toList();

        var profile = thermalProfiles.stream()
                .filter(p -> p.commodityClass() == batch.get().commodityClass())
                .findFirst();
        if (profile.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new ResolvedGraph(
                container.get(),
                asOf,
                activeSensors,
                batch.get(),
                carrier.get(),
                profile.get()
        ));
    }

    private Optional<TemporalRelation> firstActiveEdge(String fromId,
                                                       TemporalRelation.RelationType type,
                                                       Instant asOf) {
        return activeEdgesAt(fromId, type, asOf).stream().findFirst();
    }

    private Optional<Sensor> findSensor(String sensorId) {
        return sensors.stream().filter(sensor -> sensor.sensorId().equals(sensorId)).findFirst();
    }

    private Optional<PerishableBatch> findBatch(String batchId) {
        return batches.stream().filter(batch -> batch.batchId().equals(batchId)).findFirst();
    }

    private Optional<Carrier> findCarrier(String carrierId) {
        return carriers.stream().filter(carrier -> carrier.carrierId().equals(carrierId)).findFirst();
    }

    /**
     * Returns all TemporalRelation edges of a given type from {@code fromId} that were
     * active at {@code asOf}. Delegates to TemporalRelation.activeAt().
     *
     * <p>Helper extracted for testability — call this from resolve().
     */
    List<TemporalRelation> activeEdgesAt(String fromId,
                                          TemporalRelation.RelationType type,
                                          Instant asOf) {
        // TODO FR-ONT-01: implement filter
        return relations.stream()
                .filter(r -> r.fromId().equals(fromId))
                .filter(r -> r.type() == type)
                .filter(r -> r.activeAt(asOf))
                .toList();
    }
}
