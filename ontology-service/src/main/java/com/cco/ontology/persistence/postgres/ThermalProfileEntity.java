package com.cco.ontology.persistence.postgres;

import jakarta.persistence.*;

@Entity
@Table(name = "thermal_profiles")
public class ThermalProfileEntity {

    @Id
    private String commodityClass;

    private double idealTempCelsius;
    private double minTempCelsius;
    private double maxTempCelsius;
    private double baselineShelfLifeHours;

    protected ThermalProfileEntity() {}

    public ThermalProfileEntity(String commodityClass, double idealTempCelsius,
                                 double minTempCelsius, double maxTempCelsius,
                                 double baselineShelfLifeHours) {
        this.commodityClass = commodityClass;
        this.idealTempCelsius = idealTempCelsius;
        this.minTempCelsius = minTempCelsius;
        this.maxTempCelsius = maxTempCelsius;
        this.baselineShelfLifeHours = baselineShelfLifeHours;
    }

    public String getCommodityClass() { return commodityClass; }
    public double getIdealTempCelsius() { return idealTempCelsius; }
    public double getMinTempCelsius() { return minTempCelsius; }
    public double getMaxTempCelsius() { return maxTempCelsius; }
    public double getBaselineShelfLifeHours() { return baselineShelfLifeHours; }
}
