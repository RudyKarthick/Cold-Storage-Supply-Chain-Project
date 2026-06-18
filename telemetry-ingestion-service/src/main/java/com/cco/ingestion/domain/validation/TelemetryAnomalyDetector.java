package com.cco.ingestion.domain.validation;

import com.cco.ingestion.config.IngestionProperties;
import com.cco.ingestion.domain.model.CanonicalReading;
import com.cco.ingestion.domain.model.QuarantineReason;
import com.cco.ingestion.domain.model.SensorSnapshot;
import com.cco.ingestion.domain.model.TelemetryState;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class TelemetryAnomalyDetector {

    private final IngestionProperties properties;

    public TelemetryAnomalyDetector(IngestionProperties properties) {
        this.properties = properties;
    }

    public AnomalyDetectionResult check(CanonicalReading current, TelemetryState previousState) {
        if (previousState == null || previousState.lastSnapshot() == null) {
            return AnomalyDetectionResult.pass();
        }

        SensorSnapshot previous = previousState.lastSnapshot();
        if (isTeleport(current, previous)) {
            return AnomalyDetectionResult.quarantine(QuarantineReason.TELEPORTING_GPS);
        }
        if (isFrozen(current, previous)) {
            return AnomalyDetectionResult.quarantine(QuarantineReason.SENSOR_FROZEN);
        }
        return AnomalyDetectionResult.pass();
    }

    public SensorSnapshot nextSnapshot(CanonicalReading current, TelemetryState previousState) {
        SensorSnapshot previous = previousState == null ? null : previousState.lastSnapshot();
        if (previous != null && previous.sameSensorValues(current)) {
            return SensorSnapshot.from(current, previous.frozenSince());
        }
        return SensorSnapshot.from(current, current.deviceTimestamp());
    }

    private boolean isTeleport(CanonicalReading current, SensorSnapshot previous) {
        long seconds = Math.abs(Duration.between(previous.deviceTimestamp(), current.deviceTimestamp()).toSeconds());
        if (seconds == 0) {
            return false;
        }
        double distanceKm = haversineKm(
                previous.location().latitude(),
                previous.location().longitude(),
                current.location().latitude(),
                current.location().longitude()
        );
        double speedKph = distanceKm / (seconds / 3600.0);
        return speedKph > properties.getMaxGpsSpeedKph();
    }

    private boolean isFrozen(CanonicalReading current, SensorSnapshot previous) {
        if (!previous.sameSensorValues(current)) {
            return false;
        }
        long frozenSeconds = Duration.between(previous.frozenSince(), current.deviceTimestamp()).abs().toSeconds();
        return frozenSeconds >= properties.getFrozenSensorWindowSeconds();
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double earthRadiusKm = 6371.0088;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }
}
