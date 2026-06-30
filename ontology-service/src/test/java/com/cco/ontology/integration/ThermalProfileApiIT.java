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
 * Verifies that thermal profiles are seeded from config and returned correctly via REST.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ContainersConfig.class)
@Testcontainers(disabledWithoutDocker = true)
class ThermalProfileApiIT {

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
    void thermalProfileEndpointReturns200ForKnownBatch() throws Exception {
        String batchId = "batch-salmon-" + UUID.randomUUID();
        batchRepository.save(new BatchEntity(batchId, "SALMON", "LOT-001", "CUST-001"));

        mockMvc.perform(get("/batches/{batchId}/thermal-profile", batchId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commodityClass").value("SALMON"))
                .andExpect(jsonPath("$.idealTempCelsius").value(0.0))
                .andExpect(jsonPath("$.minTempCelsius").value(-2.0))
                .andExpect(jsonPath("$.maxTempCelsius").value(4.0))
                .andExpect(jsonPath("$.baselineShelfLifeHours").value(336.0));
    }

    @Test
    void tightestProfileForMixedLoadReturnsInsulinProfile() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String containerId = "container-mixed-" + suffix;
        String carrierId = "carrier-" + suffix;
        String insulinBatchId = "batch-insulin-" + suffix;
        String avocadoBatchId = "batch-avocado-" + suffix;
        Instant start = Instant.parse("2026-06-01T00:00:00Z");
        Instant asOf = Instant.parse("2026-06-15T00:00:00Z");

        containerRepository.save(new ContainerEntity(containerId, "MRKU-123456-7"));
        carrierRepository.save(new CarrierEntity(carrierId, "Miami Cold Express", "MICE"));
        batchRepository.save(new BatchEntity(insulinBatchId, "INSULIN", "LOT-INS", "CUST-INS"));
        batchRepository.save(new BatchEntity(avocadoBatchId, "AVOCADO", "LOT-AVO", "CUST-AVO"));
        relationRepository.save(new RelationEntity(containerId, carrierId, "CONTAINER_CARRIER", start, null));
        relationRepository.save(new RelationEntity(containerId, insulinBatchId, "CONTAINER_BATCH", start, null));
        relationRepository.save(new RelationEntity(containerId, avocadoBatchId, "CONTAINER_BATCH", start, null));

        mockMvc.perform(get("/batches/containers/{containerId}/tightest-profile", containerId)
                        .queryParam("asOf", asOf.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commodityClass").value("INSULIN"))
                .andExpect(jsonPath("$.idealTempCelsius").value(4.0))
                .andExpect(jsonPath("$.minTempCelsius").value(2.0))
                .andExpect(jsonPath("$.maxTempCelsius").value(8.0));
    }
}
