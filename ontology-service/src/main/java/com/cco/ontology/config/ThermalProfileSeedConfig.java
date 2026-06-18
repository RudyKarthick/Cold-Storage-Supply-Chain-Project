package com.cco.ontology.config;

import com.cco.ontology.domain.model.CommodityClass;
import com.cco.ontology.domain.model.ThermalProfile;
import com.cco.ontology.domain.port.ThermalProfileStorePort;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

/**
 * Loads thermal profiles from {@code thermal-profiles.yml} into the DB at startup.
 * This ensures profiles are config-driven and can be updated without a code change (NFR-MAINT-01).
 *
 * <p>TODO FR-ONT-03: bind CommodityProfileProperties from thermal-profiles.yml and upsert into DB
 * <p>TODO NFR-MAINT-01: if a profile already exists, update it (so a config change is picked up on restart)
 */
@Configuration
public class ThermalProfileSeedConfig {

    @Bean
    @ConfigurationProperties(prefix = "cco.thermal-profiles")
    public ThermalProfileProperties thermalProfileProperties() {
        return new ThermalProfileProperties();
    }

    @Bean
    public ApplicationRunner seedThermalProfiles(ThermalProfileStorePort store,
                                                  ThermalProfileProperties props,
                                                  OntologyProperties ontologyProperties) {
        return args -> {
            if (!ontologyProperties.isSeedThermalProfilesOnStartup()) return;
            props.getProfiles().forEach((commodityClass, profile) -> store.save(new ThermalProfile(
                    CommodityClass.valueOf(commodityClass),
                    profile.idealTempCelsius(),
                    profile.minTempCelsius(),
                    profile.maxTempCelsius(),
                    profile.baselineShelfLifeHours()
            )));
        };
    }

    public static class ThermalProfileProperties {
        private Map<String, ProfileEntry> profiles = Map.of();

        public Map<String, ProfileEntry> getProfiles() { return profiles; }
        public void setProfiles(Map<String, ProfileEntry> profiles) { this.profiles = profiles; }

        public record ProfileEntry(double idealTempCelsius, double minTempCelsius,
                                   double maxTempCelsius, double baselineShelfLifeHours) {}
    }
}
