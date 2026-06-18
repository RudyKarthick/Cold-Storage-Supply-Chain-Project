package com.cco.ontology.support;

import com.cco.ontology.domain.model.*;
import com.cco.ontology.domain.service.TemporalGraphResolver;

import java.time.Instant;
import java.util.List;

/**
 * In-memory test data builders for pure unit tests — no DB, no Spring.
 */
public class OntologyFixtures {

    public static final Instant SHIPMENT_START    = Instant.parse("2026-06-01T00:00:00Z");
    public static final Instant SHIPMENT_MIDPOINT = Instant.parse("2026-06-10T12:00:00Z");
    public static final Instant SHIPMENT_END      = Instant.parse("2026-06-20T00:00:00Z");

    public static final Instant SHIPMENT_1_START    = Instant.parse("2026-05-01T00:00:00Z");
    public static final Instant SHIPMENT_1_MIDPOINT = Instant.parse("2026-05-15T00:00:00Z");
    public static final Instant SHIPMENT_1_END      = Instant.parse("2026-05-31T00:00:00Z");

    public static final Instant BEFORE_REASSIGNMENT = Instant.parse("2026-06-08T00:00:00Z");
    public static final Instant AFTER_REASSIGNMENT  = Instant.parse("2026-06-12T00:00:00Z");
    public static final Instant REASSIGNMENT_AT     = Instant.parse("2026-06-10T00:00:00Z");

    public static TemporalGraphResolver resolverWithSingleShipment() {
        var container = new ReeferContainer("container-1", "MRKU-123456-7");
        var sensor    = new Sensor("sensor-1", "container-1", SensorPlacement.SUPPLY_AIR);
        var batch     = new PerishableBatch("batch-1", CommodityClass.SALMON, "LOT-001", "CUST-001");
        var carrier   = new Carrier("carrier-1", "Miami Cold Express", "MICE");
        var profile   = salmonProfile();

        var relations = List.of(
                new TemporalRelation("container-1", "batch-1",   TemporalRelation.RelationType.CONTAINER_BATCH,   SHIPMENT_START, SHIPMENT_END),
                new TemporalRelation("container-1", "sensor-1",  TemporalRelation.RelationType.CONTAINER_SENSOR,  SHIPMENT_START, null),
                new TemporalRelation("container-1", "carrier-1", TemporalRelation.RelationType.CONTAINER_CARRIER, SHIPMENT_START, null)
        );

        return new TemporalGraphResolver(relations,
                List.of(container), List.of(sensor), List.of(batch), List.of(carrier), List.of(profile));
    }

    public static TemporalGraphResolver resolverWithReeferReuse() {
        var container = new ReeferContainer("container-1", "MRKU-123456-7");
        var batch1    = new PerishableBatch("batch-1", CommodityClass.SALMON, "LOT-001", null);
        var batch2    = new PerishableBatch("batch-2", CommodityClass.AVOCADO, "LOT-002", null);
        var carrier   = new Carrier("carrier-1", "Miami Cold Express", "MICE");

        var relations = List.of(
                new TemporalRelation("container-1", "batch-1", TemporalRelation.RelationType.CONTAINER_BATCH,
                        SHIPMENT_1_START, SHIPMENT_1_END),
                new TemporalRelation("container-1", "batch-2", TemporalRelation.RelationType.CONTAINER_BATCH,
                        SHIPMENT_START, null),
                new TemporalRelation("container-1", "carrier-1", TemporalRelation.RelationType.CONTAINER_CARRIER,
                        SHIPMENT_1_START, null)
        );

        return new TemporalGraphResolver(relations,
                List.of(container), List.of(), List.of(batch1, batch2), List.of(carrier), List.of(salmonProfile(), avocadoProfile()));
    }

    public static TemporalGraphResolver resolverWithCarrierReassignment() {
        var container  = new ReeferContainer("container-1", "MRKU-123456-7");
        var batch      = new PerishableBatch("batch-1", CommodityClass.SALMON, "LOT-001", null);
        var oldCarrier = new Carrier("carrier-old", "Old Carrier Co", "OLDC");
        var newCarrier = new Carrier("carrier-new", "New Carrier Inc", "NEWC");

        var relations = List.of(
                new TemporalRelation("container-1", "batch-1",     TemporalRelation.RelationType.CONTAINER_BATCH,   SHIPMENT_START, null),
                new TemporalRelation("container-1", "carrier-old", TemporalRelation.RelationType.CONTAINER_CARRIER, SHIPMENT_START, REASSIGNMENT_AT),
                new TemporalRelation("container-1", "carrier-new", TemporalRelation.RelationType.CONTAINER_CARRIER, REASSIGNMENT_AT, null)
        );

        return new TemporalGraphResolver(relations,
                List.of(container), List.of(), List.of(batch), List.of(oldCarrier, newCarrier), List.of(salmonProfile()));
    }

    public static List<ThermalProfile> allProfiles() {
        return List.of(salmonProfile(), shrimpProfile(), avocadoProfile(), insulinProfile());
    }

    public static ThermalProfile salmonProfile() {
        return new ThermalProfile(CommodityClass.SALMON, 0.0, -2.0, 4.0, 336);
    }

    public static ThermalProfile shrimpProfile() {
        return new ThermalProfile(CommodityClass.SHRIMP, -1.0, -2.0, 3.0, 240);
    }

    public static ThermalProfile avocadoProfile() {
        return new ThermalProfile(CommodityClass.AVOCADO, 5.0, 4.0, 13.0, 504);
    }

    public static ThermalProfile insulinProfile() {
        return new ThermalProfile(CommodityClass.INSULIN, 4.0, 2.0, 8.0, 43800);
    }
}
