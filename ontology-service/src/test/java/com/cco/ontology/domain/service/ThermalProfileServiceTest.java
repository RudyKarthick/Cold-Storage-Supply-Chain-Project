package com.cco.ontology.domain.service;

import com.cco.ontology.domain.model.CommodityClass;
import com.cco.ontology.domain.model.ThermalProfile;
import com.cco.ontology.support.OntologyFixtures;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * PURE unit tests — no infra. Validates mixed-load tightest-tolerance resolution (FR-ONT-04).
 *
 */
class ThermalProfileServiceTest {

    @Test
    void findsProfileForKnownCommodityClass() {
        var service = new ThermalProfileService(OntologyFixtures.allProfiles());

        var profile = service.findProfile(CommodityClass.SALMON);

        assertThat(profile).isPresent();
        assertThat(profile.get().minTempCelsius()).isEqualTo(-2.0);
        assertThat(profile.get().maxTempCelsius()).isEqualTo(4.0);
    }

    @Test
    void singleCommodityLoadReturnsThatProfile() {
        var service = new ThermalProfileService(OntologyFixtures.allProfiles());

        var profile = service.resolveTightest(List.of(CommodityClass.SALMON));

        assertThat(profile).contains(OntologyFixtures.salmonProfile());
    }

    @Test
    void mixedLoadSelectsTightestTolerance() {
        var service = new ThermalProfileService(OntologyFixtures.allProfiles());

        var tightest = service.resolveTightest(List.of(CommodityClass.INSULIN, CommodityClass.AVOCADO));

        assertThat(tightest).isPresent();
        assertThat(tightest.get().minTempCelsius()).isEqualTo(4.0);
        assertThat(tightest.get().maxTempCelsius()).isEqualTo(8.0);
        assertThat(tightest.get().baselineShelfLifeHours()).isEqualTo(504.0);
    }

    @Test
    void emptyLoadReturnsEmpty() {
        var service = new ThermalProfileService(OntologyFixtures.allProfiles());

        assertThat(service.resolveTightest(List.of())).isEmpty();
    }
}
