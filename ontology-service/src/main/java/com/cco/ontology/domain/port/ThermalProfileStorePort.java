package com.cco.ontology.domain.port;

import com.cco.ontology.domain.model.CommodityClass;
import com.cco.ontology.domain.model.ThermalProfile;

import java.util.List;
import java.util.Optional;

/**
 * TODO FR-ONT-03: profiles are seeded from thermal-profiles.yml via ThermalProfileSeedConfig.
 * TODO NFR-MAINT-01: thresholds change without redeploy — loaded from DB, not code constants.
 */
public interface ThermalProfileStorePort {

    Optional<ThermalProfile> findByCommodityClass(CommodityClass commodityClass);

    List<ThermalProfile> findAll();

    void save(ThermalProfile profile);
}
