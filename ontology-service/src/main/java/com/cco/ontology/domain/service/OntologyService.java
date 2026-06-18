package com.cco.ontology.domain.service;

import com.cco.ontology.domain.model.ResolvedGraph;
import com.cco.ontology.domain.model.TemporalRelation;
import com.cco.ontology.domain.model.ThermalProfile;
import com.cco.ontology.domain.port.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Application-layer orchestrator. Wires ports → domain services → returns results to the API.
 *
 * <p>TODO FR-ONT-01: implement resolveGraph() — load relations from store, build resolver, call resolve()
 * <p>TODO FR-ONT-03: implement getThermalProfile() — delegate to ThermalProfileStorePort
 * <p>TODO FR-ONT-04: implement resolveTightestTolerance() — load batch profiles, delegate to ThermalProfileService
 * <p>TODO EC-BIZ-03: implement registerAssignment() / closeAssignment() for mid-shipment changes
 */
@Service
public class OntologyService {

    private final ContainerStorePort containerStore;
    private final BatchStorePort batchStore;
    private final RelationStorePort relationStore;
    private final ThermalProfileStorePort thermalProfileStore;
    private final CarrierStorePort carrierStore;

    public OntologyService(ContainerStorePort containerStore,
                           BatchStorePort batchStore,
                           RelationStorePort relationStore,
                           ThermalProfileStorePort thermalProfileStore,
                           CarrierStorePort carrierStore) {
        this.containerStore = containerStore;
        this.batchStore = batchStore;
        this.relationStore = relationStore;
        this.thermalProfileStore = thermalProfileStore;
        this.carrierStore = carrierStore;
    }

    /**
     * Resolves the entity graph for a container as it existed at the given timestamp. FR-ONT-01.
     * TODO FR-ONT-01: load all edges from relationStore, build TemporalGraphResolver, call resolve()
     */
    public Optional<ResolvedGraph> resolveGraph(String containerId, Instant asOf) {
        var container = containerStore.findById(containerId);
        if (container.isEmpty()) {
            return Optional.empty();
        }

        var batchEdge = relationStore.findActiveAt(
                containerId, TemporalRelation.RelationType.CONTAINER_BATCH, asOf).stream().findFirst();
        var carrierEdge = relationStore.findActiveAt(
                containerId, TemporalRelation.RelationType.CONTAINER_CARRIER, asOf).stream().findFirst();
        if (batchEdge.isEmpty() && carrierEdge.isEmpty()) {
            return Optional.empty();
        }
        if (batchEdge.isEmpty() || carrierEdge.isEmpty()) {
            return Optional.empty();
        }

        var batch = batchStore.findById(batchEdge.get().toId());
        var carrier = carrierStore.findById(carrierEdge.get().toId());
        if (batch.isEmpty() || carrier.isEmpty()) {
            return Optional.empty();
        }

        return thermalProfileStore.findByCommodityClass(batch.get().commodityClass())
                .map(profile -> new ResolvedGraph(container.get(), asOf, List.of(), batch.get(), carrier.get(), profile));
    }

    /**
     * Returns the thermal profile for a batch. FR-ONT-03.
     * TODO FR-ONT-03: batchStore.findById → thermalProfileStore.findByCommodityClass
     */
    public Optional<ThermalProfile> getThermalProfile(String batchId) {
        return batchStore.findById(batchId)
                .flatMap(batch -> thermalProfileStore.findByCommodityClass(batch.commodityClass()));
    }

    public Optional<ThermalProfile> resolveTightestTolerance(String containerId, Instant asOf) {
        var commodityClasses = relationStore.findActiveAt(
                        containerId, TemporalRelation.RelationType.CONTAINER_BATCH, asOf)
                .stream()
                .map(TemporalRelation::toId)
                .map(batchStore::findById)
                .flatMap(Optional::stream)
                .map(com.cco.ontology.domain.model.PerishableBatch::commodityClass)
                .toList();
        return new ThermalProfileService(thermalProfileStore.findAll()).resolveTightest(commodityClasses);
    }

    /**
     * Closes the current active relation and opens a new one. EC-BIZ-03.
     * TODO EC-BIZ-03: close old edge (set validTo = now), persist new edge
     */
    public void reassign(String containerId, String newToId,
                         TemporalRelation.RelationType type, Instant effectiveAt) {
        relationStore.save(new TemporalRelation(containerId, newToId, type, effectiveAt, null));
    }
}
