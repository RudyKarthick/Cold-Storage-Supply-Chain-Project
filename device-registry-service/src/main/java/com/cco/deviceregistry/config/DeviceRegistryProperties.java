package com.cco.deviceregistry.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cco.device-registry")
public class DeviceRegistryProperties {

    private int livenessTimeoutMinutes = 5;
    private int shadowTtlDays = 7;
    private double batteryThreshold = 3.4;
    private long frozenSensorWindowSeconds = 3600;

    public int getLivenessTimeoutMinutes() { return livenessTimeoutMinutes; }
    public void setLivenessTimeoutMinutes(int livenessTimeoutMinutes) {
        this.livenessTimeoutMinutes = livenessTimeoutMinutes;
    }

    public int getShadowTtlDays() { return shadowTtlDays; }
    public void setShadowTtlDays(int shadowTtlDays) { this.shadowTtlDays = shadowTtlDays; }

    public double getBatteryThreshold() { return batteryThreshold; }
    public void setBatteryThreshold(double batteryThreshold) { this.batteryThreshold = batteryThreshold; }

    public long getFrozenSensorWindowSeconds() { return frozenSensorWindowSeconds; }
    public void setFrozenSensorWindowSeconds(long frozenSensorWindowSeconds) {
        this.frozenSensorWindowSeconds = frozenSensorWindowSeconds;
    }
}
