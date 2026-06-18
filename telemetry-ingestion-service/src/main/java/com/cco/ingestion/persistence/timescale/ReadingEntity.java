package com.cco.ingestion.persistence.timescale;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "readings")
public class ReadingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String deviceId;

    @Column(nullable = false)
    private String containerId;

    private long sequenceNumber;

    @Column(nullable = false)
    private Instant deviceTimestamp;

    @Column(nullable = false)
    private Instant ingestedAt;

    private double temperatureCelsius;
    private double relativeHumidity;
    private double latitude;
    private double longitude;
    private boolean doorOpen;
    private double batteryVoltage;

    protected ReadingEntity() {}

    public ReadingEntity(String deviceId, String containerId, long sequenceNumber,
                         Instant deviceTimestamp, Instant ingestedAt,
                         double temperatureCelsius, double relativeHumidity,
                         double latitude, double longitude,
                         boolean doorOpen, double batteryVoltage) {
        this.deviceId = deviceId;
        this.containerId = containerId;
        this.sequenceNumber = sequenceNumber;
        this.deviceTimestamp = deviceTimestamp;
        this.ingestedAt = ingestedAt;
        this.temperatureCelsius = temperatureCelsius;
        this.relativeHumidity = relativeHumidity;
        this.latitude = latitude;
        this.longitude = longitude;
        this.doorOpen = doorOpen;
        this.batteryVoltage = batteryVoltage;
    }

    public Long getId() { return id; }
    public String getDeviceId() { return deviceId; }
    public String getContainerId() { return containerId; }
    public long getSequenceNumber() { return sequenceNumber; }
    public Instant getDeviceTimestamp() { return deviceTimestamp; }
    public Instant getIngestedAt() { return ingestedAt; }
    public double getTemperatureCelsius() { return temperatureCelsius; }
    public double getRelativeHumidity() { return relativeHumidity; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public boolean isDoorOpen() { return doorOpen; }
    public double getBatteryVoltage() { return batteryVoltage; }
}
