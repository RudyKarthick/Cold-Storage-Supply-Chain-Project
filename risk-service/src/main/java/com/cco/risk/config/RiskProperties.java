package com.cco.risk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cco.risk")
public class RiskProperties {

    private double warningThresholdHours = 24.0;
    private double criticalThresholdHours = 8.0;
    private int requiredBreachCount = 3;
    private int requiredRecoveryCount = 5;
    private double uncertaintyThresholdHours = 6.0;
    private double uncertaintyEarlyFactor = 1.5;

    public double getWarningThresholdHours() {
        return warningThresholdHours;
    }

    public void setWarningThresholdHours(double warningThresholdHours) {
        this.warningThresholdHours = warningThresholdHours;
    }

    public double getCriticalThresholdHours() {
        return criticalThresholdHours;
    }

    public void setCriticalThresholdHours(double criticalThresholdHours) {
        this.criticalThresholdHours = criticalThresholdHours;
    }

    public int getRequiredBreachCount() {
        return requiredBreachCount;
    }

    public void setRequiredBreachCount(int requiredBreachCount) {
        this.requiredBreachCount = requiredBreachCount;
    }

    public int getRequiredRecoveryCount() {
        return requiredRecoveryCount;
    }

    public void setRequiredRecoveryCount(int requiredRecoveryCount) {
        this.requiredRecoveryCount = requiredRecoveryCount;
    }

    public double getUncertaintyThresholdHours() {
        return uncertaintyThresholdHours;
    }

    public void setUncertaintyThresholdHours(double uncertaintyThresholdHours) {
        this.uncertaintyThresholdHours = uncertaintyThresholdHours;
    }

    public double getUncertaintyEarlyFactor() {
        return uncertaintyEarlyFactor;
    }

    public void setUncertaintyEarlyFactor(double uncertaintyEarlyFactor) {
        this.uncertaintyEarlyFactor = uncertaintyEarlyFactor;
    }
}
