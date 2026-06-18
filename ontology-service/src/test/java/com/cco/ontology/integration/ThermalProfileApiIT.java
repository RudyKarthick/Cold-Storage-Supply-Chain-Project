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
 * Verifies that thermal profiles are seeded from config and returned correctly via REST.
 *
 * <p>TODO FR-ONT-03: assert GET /batches/{id}/thermal-profile returns the seeded profile
 * <p>TODO NFR-MAINT-01: assert profile values match thermal-profiles.yml (not hardcoded)
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ContainersConfig.class)
@Testcontainers(disabledWithoutDocker = true)
class ThermalProfileApiIT {

    @Autowired
    MockMvc mockMvc;

    @Test
    void thermalProfileEndpointReturns200ForKnownBatch() throws Exception {
        // TODO FR-ONT-03: seed a SALMON batch, GET /batches/{id}/thermal-profile, assert 200
    }

    @Test
    void tightestProfileForMixedLoadReturnsInsulinProfile() throws Exception {
        // TODO FR-ONT-04: seed INSULIN + AVOCADO batches in same container,
        // GET /containers/{id}/tightest-profile, assert response has INSULIN tolerances
    }
}
