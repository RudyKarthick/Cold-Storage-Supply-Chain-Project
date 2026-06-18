package com.cco.bff.service;

import com.cco.bff.api.dto.ContainerDetailView;
import com.cco.bff.api.dto.FleetView;
import com.cco.bff.clients.AgentClient;
import com.cco.bff.clients.AuditClient;
import com.cco.bff.clients.NotificationClient;
import com.cco.bff.clients.OntologyClient;
import com.cco.bff.clients.RiskClient;
import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.AlertView;
import com.cco.bff.readmodel.FleetReadModelStore;
import com.cco.common.time.TimeWindow;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.function.Supplier;

@Service
public class AggregationService {

    private final FleetReadModelStore store;
    private final OntologyClient ontologyClient;
    private final RiskClient riskClient;
    private final NotificationClient notificationClient;
    private final AuditClient auditClient;
    private final AgentClient agentClient;

    public AggregationService(FleetReadModelStore store,
                              OntologyClient ontologyClient,
                              RiskClient riskClient,
                              NotificationClient notificationClient,
                              AuditClient auditClient,
                              AgentClient agentClient) {
        this.store = store;
        this.ontologyClient = ontologyClient;
        this.riskClient = riskClient;
        this.notificationClient = notificationClient;
        this.auditClient = auditClient;
        this.agentClient = agentClient;
    }

    public FleetView fleet() {
        return FleetView.from(store.all());
    }

    public ContainerDetailView detail(String containerId) {
        var fleetState = store.find(containerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Container not found: " + containerId));
        return new ContainerDetailView(
                containerId,
                fleetState,
                optionalJson(() -> ontologyClient.graph(containerId)),
                optionalJson(() -> riskClient.currentRisk(containerId)),
                optionalAlerts().stream()
                        .filter(alert -> containerId.equals(alert.containerId()))
                        .toList(),
                optionalJson(() -> auditClient.lineage(containerId, TimeWindow.allTime())),
                optionalAgentStatus()
        );
    }

    private JsonNode optionalJson(Supplier<JsonNode> supplier) {
        try {
            return supplier.get();
        } catch (WebClientResponseException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                return null;
            }
            throw ex;
        }
    }

    private List<AlertView> optionalAlerts() {
        try {
            return notificationClient.openAlerts();
        } catch (WebClientResponseException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                return List.of();
            }
            throw ex;
        }
    }

    private AgentStatusView optionalAgentStatus() {
        try {
            return agentClient.status();
        } catch (WebClientResponseException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                return null;
            }
            throw ex;
        }
    }
}
