package com.cco.ontology.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * TODO NFR-MAINT-01: all thresholds come from config, never from code constants.
 */
@ConfigurationProperties(prefix = "cco.ontology")
public class OntologyProperties {

    private boolean seedThermalProfilesOnStartup = true;

    public boolean isSeedThermalProfilesOnStartup() { return seedThermalProfilesOnStartup; }
    public void setSeedThermalProfilesOnStartup(boolean v) { this.seedThermalProfilesOnStartup = v; }
}
