package com.cco.bff.api.dto;

import com.cco.bff.readmodel.FleetReadModel;
import com.cco.events.common.RiskLevel;
import com.cco.events.device.DeviceAlert;

import java.time.Instant;
import java.util.List;

public record FleetView(List<ContainerSummary> containers) {

    public static FleetView from(List<FleetReadModel> rows) {
        return new FleetView(rows.stream().map(ContainerSummary::from).toList());
    }

    public record ContainerSummary(
            String containerId,
            RiskLevel riskLevel,
            boolean telemetryLost,
            DeviceAlert.AlertType latestAlertType,
            Instant updatedAt,
            Double latitude,
            Double longitude
    ) {
        static ContainerSummary from(FleetReadModel row) {
            Instant updatedAt = row.latestAlertAt() != null ? row.latestAlertAt() : row.riskUpdatedAt();
            return new ContainerSummary(row.containerId(), row.riskLevel(), row.telemetryLost(),
                    row.latestAlertType(), updatedAt, row.latitude(), row.longitude());
        }
    }
}
