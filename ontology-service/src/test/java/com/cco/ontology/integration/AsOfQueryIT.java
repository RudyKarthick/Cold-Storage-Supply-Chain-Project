package com.cco.ontology.integration;

import com.cco.ontology.persistence.postgres.BatchEntity;
import com.cco.ontology.persistence.postgres.BatchRepository;
import com.cco.ontology.persistence.postgres.CarrierEntity;
import com.cco.ontology.persistence.postgres.CarrierRepository;
import com.cco.ontology.persistence.postgres.ContainerEntity;
import com.cco.ontology.persistence.postgres.ContainerRepository;
import com.cco.ontology.persistence.postgres.RelationEntity;
import com.cco.ontology.persistence.postgres.RelationRepository;
import com.cco.ontology.support.ContainersConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies that mid-shipment reassignment resolves correctly via the REST API.
 * Uses Testcontainers (Postgres only — no Kafka/Valkey). (EC-BIZ-03)
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ContainersConfig.class)
@Testcontainers(disabledWithoutDocker = true)
class AsOfQueryIT {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ContainerRepository containerRepository;
    @Autowired
    BatchRepository batchRepository;
    @Autowired
    CarrierRepository carrierRepository;
    @Autowired
    RelationRepository relationRepository;

    @BeforeEach
    void cleanGraphTables() {
        relationRepository.deleteAll();
        batchRepository.deleteAll();
        carrierRepository.deleteAll();
        containerRepository.deleteAll();
    }

    @Test
    void healthEndpointIsUp() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void asOfQueryReturns200ForKnownContainer() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String containerId = "container-" + suffix;
        String batchId = "batch-" + suffix;
        String carrierId = "carrier-" + suffix;
        Instant start = Instant.parse("2026-06-01T00:00:00Z");
        Instant asOf = Instant.parse("2026-06-10T00:00:00Z");

        seedContainerBatchCarrier(containerId, batchId, carrierId, "SALMON", start);

        mockMvc.perform(get("/containers/{containerId}/as-of/{asOf}", containerId, asOf))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.containerId").value(containerId))
                .andExpect(jsonPath("$.batch.batchId").value(batchId))
                .andExpect(jsonPath("$.batch.thermalProfile.commodityClass").value("SALMON"))
                .andExpect(jsonPath("$.carrier.carrierId").value(carrierId));
    }

    @Test
    void midShipmentCarrierReassignmentResolvesCorrectly() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String containerId = "container-" + suffix;
        String batchId = "batch-" + suffix;
        String oldCarrierId = "carrier-old-" + suffix;
        String newCarrierId = "carrier-new-" + suffix;
        Instant start = Instant.parse("2026-06-01T00:00:00Z");
        Instant reassignedAt = Instant.parse("2026-06-10T00:00:00Z");

        containerRepository.save(new ContainerEntity(containerId, "MRKU-123456-7"));
        batchRepository.save(new BatchEntity(batchId, "SALMON", "LOT-001", "CUST-001"));
        carrierRepository.save(new CarrierEntity(oldCarrierId, "Old Carrier Co", "OLDC"));
        carrierRepository.save(new CarrierEntity(newCarrierId, "New Carrier Inc", "NEWC"));
        relationRepository.save(new RelationEntity(containerId, batchId, "CONTAINER_BATCH", start, null));
        relationRepository.save(new RelationEntity(containerId, oldCarrierId, "CONTAINER_CARRIER", start, reassignedAt));
        relationRepository.save(new RelationEntity(containerId, newCarrierId, "CONTAINER_CARRIER", reassignedAt, null));

        mockMvc.perform(get("/containers/{containerId}/as-of/{asOf}",
                        containerId, Instant.parse("2026-06-08T00:00:00Z")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.carrier.carrierId").value(oldCarrierId));

        mockMvc.perform(get("/containers/{containerId}/as-of/{asOf}",
                        containerId, Instant.parse("2026-06-12T00:00:00Z")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.carrier.carrierId").value(newCarrierId));
    }

    private void seedContainerBatchCarrier(String containerId,
                                           String batchId,
                                           String carrierId,
                                           String commodityClass,
                                           Instant start) {
        containerRepository.save(new ContainerEntity(containerId, "MRKU-123456-7"));
        batchRepository.save(new BatchEntity(batchId, commodityClass, "LOT-001", "CUST-001"));
        carrierRepository.save(new CarrierEntity(carrierId, "Miami Cold Express", "MICE"));
        relationRepository.save(new RelationEntity(containerId, batchId, "CONTAINER_BATCH", start, null));
        relationRepository.save(new RelationEntity(containerId, carrierId, "CONTAINER_CARRIER", start, null));
    }
}
