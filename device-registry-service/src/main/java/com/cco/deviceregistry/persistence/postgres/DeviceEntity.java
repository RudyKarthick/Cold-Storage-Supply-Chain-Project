package com.cco.deviceregistry.persistence.postgres;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "devices")
public class DeviceEntity {

    @Id
    private String deviceId;
    private String containerId;
    private String carrierId;
    private Instant registeredAt;
    private boolean active;
    private Double latitude;
    private Double longitude;

    protected DeviceEntity() {
    }

    public DeviceEntity(String deviceId, String containerId, String carrierId, Instant registeredAt, boolean active,
                        Double latitude, Double longitude) {
        this.deviceId = deviceId;
        this.containerId = containerId;
        this.carrierId = carrierId;
        this.registeredAt = registeredAt;
        this.active = active;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getDeviceId() { return deviceId; }
    public String getContainerId() { return containerId; }
    public String getCarrierId() { return carrierId; }
    public Instant getRegisteredAt() { return registeredAt; }
    public boolean isActive() { return active; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }

    // TODO DR-IDENT-01, SEC-IOT-01: add certificate relationship metadata after use cases are implemented.
}
