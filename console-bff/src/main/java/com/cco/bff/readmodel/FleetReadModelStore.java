package com.cco.bff.readmodel;

import com.cco.events.common.RiskLevel;
import com.cco.events.device.DeviceAlert;
import com.cco.events.risk.RiskStateTransition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class FleetReadModelStore {

    private final ConcurrentMap<String, FleetReadModel> rows = new ConcurrentHashMap<>();
    private final RiskStateSnapshotReader riskStateSnapshotReader;

    public FleetReadModelStore() {
        this.riskStateSnapshotReader = null;
    }

    @Autowired
    public FleetReadModelStore(ObjectProvider<RiskStateSnapshotReader> riskStateSnapshotReader) {
        this.riskStateSnapshotReader = riskStateSnapshotReader.getIfAvailable();
    }

    FleetReadModelStore(RiskStateSnapshotReader riskStateSnapshotReader) {
        this.riskStateSnapshotReader = riskStateSnapshotReader;
    }

    public void apply(RiskStateTransition transition) {
        rows.compute(transition.containerId(), (containerId, current) -> new FleetReadModel(
                containerId,
                transition.to() == null ? RiskLevel.SAFE : transition.to(),
                transition.predictionId(),
                transition.occurredAt(),
                current != null && current.telemetryLost(),
                current == null ? null : current.latestAlertType(),
                current == null ? null : current.latestAlertAt(),
                current == null ? null : current.latitude(),
                current == null ? null : current.longitude()
        ));
    }

    public void apply(DeviceAlert alert) {
        rows.compute(alert.containerId(), (containerId, current) -> new FleetReadModel(
                containerId,
                current == null ? RiskLevel.SAFE : current.riskLevel(),
                current == null ? null : current.lastPredictionId(),
                current == null ? null : current.riskUpdatedAt(),
                alert.type() == DeviceAlert.AlertType.TELEMETRY_LOST || (current != null && current.telemetryLost()),
                alert.type(),
                alert.detectedAt(),
                current == null ? null : current.latitude(),
                current == null ? null : current.longitude()
        ));
    }

    public List<FleetReadModel> all() {
        Map<String, FleetReadModel> merged = new HashMap<>();
        if (riskStateSnapshotReader != null) {
            riskStateSnapshotReader.all().forEach(row -> merged.put(row.containerId(), row));
        }
        rows.values().forEach(row -> merged.merge(row.containerId(), row, this::merge));
        return merged.values().stream()
                .sorted(Comparator.comparing(FleetReadModel::containerId))
                .toList();
    }

    public Optional<FleetReadModel> find(String containerId) {
        FleetReadModel current = rows.get(containerId);
        if (riskStateSnapshotReader == null) {
            return Optional.ofNullable(current);
        }
        return riskStateSnapshotReader.find(containerId)
                .map(snapshot -> current == null ? snapshot : merge(snapshot, current))
                .or(() -> Optional.ofNullable(current));
    }

    public void clear() {
        rows.clear();
    }

    private FleetReadModel merge(FleetReadModel snapshot, FleetReadModel current) {
        boolean hasProjectedRisk = current.riskUpdatedAt() != null;
        return new FleetReadModel(
                current.containerId(),
                hasProjectedRisk ? current.riskLevel() : snapshot.riskLevel(),
                hasProjectedRisk ? current.lastPredictionId() : snapshot.lastPredictionId(),
                hasProjectedRisk ? current.riskUpdatedAt() : snapshot.riskUpdatedAt(),
                current.telemetryLost(),
                current.latestAlertType(),
                current.latestAlertAt(),
                current.latitude() != null ? current.latitude() : snapshot.latitude(),
                current.longitude() != null ? current.longitude() : snapshot.longitude()
        );
    }
}
