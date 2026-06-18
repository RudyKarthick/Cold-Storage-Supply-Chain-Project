package com.cco.ontology.domain.service;

import com.cco.ontology.domain.model.CommodityClass;
import com.cco.ontology.domain.model.ThermalProfile;

import java.util.List;
import java.util.Optional;

/**
 * PURE domain class — no Spring/JPA imports.
 * Resolves thermal tolerances, including mixed-load tightest-tolerance selection.
 *
 * <p>SRS requirements:
 * <ul>
 *   <li>FR-ONT-03: look up per-commodity thermal profile from a provided list (config-driven)
 *   <li>FR-ONT-04: for mixed loads, return the profile with the tightest (most restrictive) tolerance
 *   <li>NFR-MAINT-01: profiles are data, not code — caller injects them from the store
 * </ul>
 *
 * <p>TODO FR-ONT-03: implement findProfile()
 * <p>TODO FR-ONT-04: implement resolveTightest() — delegate to ThermalProfile.tighterOf()
 */
public class ThermalProfileService {

    private final List<ThermalProfile> profiles;

    public ThermalProfileService(List<ThermalProfile> profiles) {
        this.profiles = profiles;
    }

    /**
     * Returns the thermal profile for a given commodity class.
     * TODO FR-ONT-03: implement
     */
    public Optional<ThermalProfile> findProfile(CommodityClass commodityClass) {
        return profiles.stream()
                .filter(profile -> profile.commodityClass() == commodityClass)
                .findFirst();
    }

    /**
     * Given a set of commodity classes in a mixed load, returns the single most
     * restrictive thermal profile. FR-ONT-04.
     *
     * <p>TODO FR-ONT-04: fold over profiles using ThermalProfile.tighterOf()
     */
    public Optional<ThermalProfile> resolveTightest(List<CommodityClass> commodityClasses) {
        return commodityClasses.stream()
                .map(this::findProfile)
                .flatMap(Optional::stream)
                .reduce(ThermalProfile::tighterOf);
    }
}
