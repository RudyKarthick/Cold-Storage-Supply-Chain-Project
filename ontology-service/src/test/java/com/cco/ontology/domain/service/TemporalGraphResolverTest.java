package com.cco.ontology.domain.service;

import com.cco.ontology.domain.model.*;
import com.cco.ontology.support.OntologyFixtures;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * PURE unit tests — zero infra, no Testcontainers, no Spring context.
 * All data is in-memory; these must be fast (<1 s total).
 *
 * <p>Critical correctness scenarios per the architecture:
 * <ul>
 *   <li>FR-ONT-01: as-of resolves the correct snapshot
 *   <li>FR-ONT-02: reefer reuse — different batches in different time windows
 *   <li>EC-BIZ-03: mid-shipment reassignment
 * </ul>
 *
 */
class TemporalGraphResolverTest {

    @Nested
    class AsOfResolution {

        @Test
        void returnsGraphActiveAtRequestedTimestamp() {
            var resolver = OntologyFixtures.resolverWithSingleShipment();

            var graph = resolver.resolve("container-1", OntologyFixtures.SHIPMENT_MIDPOINT);

            assertThat(graph).isPresent();
            assertThat(graph.get().container().containerId()).isEqualTo("container-1");
            assertThat(graph.get().batch().batchId()).isEqualTo("batch-1");
            assertThat(graph.get().sensors()).extracting(Sensor::sensorId).containsExactly("sensor-1");
            assertThat(graph.get().carrier().carrierId()).isEqualTo("carrier-1");
            assertThat(graph.get().effectiveProfile().commodityClass()).isEqualTo(CommodityClass.SALMON);
        }

        @Test
        void returnsEmptyWhenNoRelationActiveAtTimestamp() {
            var resolver = OntologyFixtures.resolverWithSingleShipment();

            assertThat(resolver.resolve("container-1", Instant.EPOCH)).isEmpty();
        }

        @Test
        void validFromBoundaryIsIncluded() {
            var resolver = OntologyFixtures.resolverWithSingleShipment();

            var graph = resolver.resolve("container-1", OntologyFixtures.SHIPMENT_START);

            assertThat(graph).isPresent();
            assertThat(graph.get().batch().batchId()).isEqualTo("batch-1");
        }

        @Test
        void validToBoundaryIsExcluded() {
            var resolver = OntologyFixtures.resolverWithSingleShipment();

            assertThat(resolver.resolve("container-1", OntologyFixtures.SHIPMENT_END)).isEmpty();
        }
    }

    @Nested
    class ReeferReuse {

        @Test
        void twoShipmentsOnSameContainerResolveIndependently() {
            var resolver = OntologyFixtures.resolverWithReeferReuse();

            var shipment1 = resolver.resolve("container-1", OntologyFixtures.SHIPMENT_1_MIDPOINT);
            var shipment2 = resolver.resolve("container-1", OntologyFixtures.SHIPMENT_MIDPOINT);

            assertThat(shipment1).isPresent();
            assertThat(shipment1.get().batch().batchId()).isEqualTo("batch-1");
            assertThat(shipment1.get().effectiveProfile().commodityClass()).isEqualTo(CommodityClass.SALMON);
            assertThat(shipment2).isPresent();
            assertThat(shipment2.get().batch().batchId()).isEqualTo("batch-2");
            assertThat(shipment2.get().effectiveProfile().commodityClass()).isEqualTo(CommodityClass.AVOCADO);
        }
    }

    @Nested
    class MidShipmentReassignment {

        @Test
        void carrierReassignmentResolvesCorrectCarrierAtEachPoint() {
            var resolver = OntologyFixtures.resolverWithCarrierReassignment();

            var before = resolver.resolve("container-1", OntologyFixtures.BEFORE_REASSIGNMENT);
            var after = resolver.resolve("container-1", OntologyFixtures.AFTER_REASSIGNMENT);

            assertThat(before).isPresent();
            assertThat(before.get().carrier().carrierId()).isEqualTo("carrier-old");
            assertThat(after).isPresent();
            assertThat(after.get().carrier().carrierId()).isEqualTo("carrier-new");
        }
    }

    @Nested
    class ActiveEdgesHelper {

        @Test
        void activeEdgesAtFiltersCorrectlyByTimeAndType() {
            var validFrom = Instant.parse("2026-06-01T00:00:00Z");
            var validTo   = Instant.parse("2026-06-30T00:00:00Z");
            var inside    = Instant.parse("2026-06-15T00:00:00Z");
            var outside   = Instant.parse("2026-07-01T00:00:00Z");

            var edge = new TemporalRelation("c1", "b1",
                    TemporalRelation.RelationType.CONTAINER_BATCH, validFrom, validTo);

            var resolver = new TemporalGraphResolver(
                    List.of(edge), List.of(), List.of(), List.of(), List.of(), List.of());

            assertThat(resolver.activeEdgesAt("c1", TemporalRelation.RelationType.CONTAINER_BATCH, inside))
                    .hasSize(1);
            assertThat(resolver.activeEdgesAt("c1", TemporalRelation.RelationType.CONTAINER_BATCH, outside))
                    .isEmpty();
        }

        @Test
        void openIntervalEdgeIsActiveAfterValidFrom() {
            var validFrom = Instant.parse("2026-06-01T00:00:00Z");
            var edge = new TemporalRelation("c1", "b1",
                    TemporalRelation.RelationType.CONTAINER_BATCH, validFrom, null); // open

            var resolver = new TemporalGraphResolver(
                    List.of(edge), List.of(), List.of(), List.of(), List.of(), List.of());

            assertThat(resolver.activeEdgesAt("c1", TemporalRelation.RelationType.CONTAINER_BATCH,
                    Instant.parse("2026-12-01T00:00:00Z")))
                    .hasSize(1);
        }

        @Test
        void validFromIsInclusiveAndValidToIsExclusive() {
            var validFrom = Instant.parse("2026-06-01T00:00:00Z");
            var validTo = Instant.parse("2026-06-30T00:00:00Z");
            var edge = new TemporalRelation("c1", "b1",
                    TemporalRelation.RelationType.CONTAINER_BATCH, validFrom, validTo);

            var resolver = new TemporalGraphResolver(
                    List.of(edge), List.of(), List.of(), List.of(), List.of(), List.of());

            assertThat(resolver.activeEdgesAt("c1", TemporalRelation.RelationType.CONTAINER_BATCH, validFrom))
                    .hasSize(1);
            assertThat(resolver.activeEdgesAt("c1", TemporalRelation.RelationType.CONTAINER_BATCH, validTo))
                    .isEmpty();
        }
    }
}
