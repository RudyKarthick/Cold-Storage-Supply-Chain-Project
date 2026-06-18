package com.cco.ontology.integration;

import com.cco.ontology.support.ContainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies that mid-shipment reassignment resolves correctly via the REST API.
 * Uses Testcontainers (Postgres only — no Kafka/Valkey). (EC-BIZ-03)
 *
 * <p>TODO FR-ONT-01: seed container + two carrier relations with overlapping time windows,
 *                    GET /containers/{id}/as-of/{ts}, assert correct carrier in response
 * <p>TODO EC-BIZ-03: assert that asOf before reassignment → old carrier; after → new carrier
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ContainersConfig.class)
@Testcontainers(disabledWithoutDocker = true)
class AsOfQueryIT {

    @Autowired
    MockMvc mockMvc;

    @Test
    void healthEndpointIsUp() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void asOfQueryReturns200ForKnownContainer() throws Exception {
        // TODO FR-ONT-01: seed a container and relation, then assert 200 + correct body
    }

    @Test
    void midShipmentCarrierReassignmentResolvesCorrectly() throws Exception {
        // TODO EC-BIZ-03: seed two CONTAINER_CARRIER edges (old closed, new open),
        // call as-of before close timestamp → old carrier; after → new carrier
    }
}
