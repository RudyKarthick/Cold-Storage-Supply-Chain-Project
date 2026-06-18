package com.cco.bff.api.dto;

import com.cco.bff.readmodel.FleetReadModel;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public record ContainerDetailView(
        String containerId,
        FleetReadModel fleetState,
        JsonNode ontology,
        JsonNode risk,
        List<AlertView> openAlerts,
        JsonNode auditLineage,
        AgentStatusView agentStatus
) {
}
