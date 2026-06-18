package com.cco.ontology.domain.model;

/**
 * Commodity classes with distinct thermal degradation kinetics.
 * Each maps to a ThermalProfile loaded from config (NFR-MAINT-01 — never hardcoded).
 *
 * <p>TODO FR-RUL-02: rul-service trains a separate model per CommodityClass.
 * <p>TODO EC-MOD-02: OOD commodity (unseen class) must flag + fall back to ontology rule limits.
 */
public enum CommodityClass {
    SALMON,
    SHRIMP,
    AVOCADO,
    MANGO,
    INSULIN,
    FROZEN_VACCINE,
    GENERIC_PRODUCE,
    GENERIC_PHARMA
}
