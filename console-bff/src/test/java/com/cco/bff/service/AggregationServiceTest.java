package com.cco.bff.service;

import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.AlertView;
import com.cco.bff.api.dto.KillSwitchRequest;
import com.cco.bff.api.dto.SnoozeRequest;
import com.cco.bff.clients.AgentClient;
import com.cco.bff.clients.AuditClient;
import com.cco.bff.clients.NotificationClient;
import com.cco.bff.clients.OntologyClient;
import com.cco.bff.clients.RiskClient;
import com.cco.bff.readmodel.FleetReadModelStore;
import com.cco.common.time.TimeWindow;
import com.cco.events.common.RiskLevel;
import com.cco.events.risk.RiskStateTransition;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AggregationServiceTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void composesContainerDetailFromReadModelAndUpstreamClients() throws Exception {
        FleetReadModelStore store = new FleetReadModelStore();
        store.apply(new RiskStateTransition("transition-1", "CONT-1", RiskLevel.SAFE, RiskLevel.CRITICAL,
                RiskStateTransition.TransitionReason.RUL_BREACH, Instant.parse("2026-06-10T12:00:00Z"), "prediction-1"));
        AggregationService service = new AggregationService(
                store,
                containerId -> json("{\"containerId\":\"" + containerId + "\",\"batch\":{\"batchId\":\"batch-1\"}}"),
                containerId -> json("{\"containerId\":\"" + containerId + "\",\"level\":\"CRITICAL\"}"),
                new FakeNotificationClient(),
                (containerId, window) -> json("{\"records\":[{\"eventId\":\"decision-1\"}]}"),
                new FakeAgentClient()
        );

        var detail = service.detail("CONT-1");

        assertThat(detail.containerId()).isEqualTo("CONT-1");
        assertThat(detail.fleetState().riskLevel()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(detail.ontology().path("batch").path("batchId").asText()).isEqualTo("batch-1");
        assertThat(detail.risk().path("level").asText()).isEqualTo("CRITICAL");
        assertThat(detail.openAlerts()).hasSize(1);
        assertThat(detail.auditLineage().path("records")).hasSize(1);
        assertThat(detail.agentStatus().killSwitchEnabled()).isTrue();
    }

    @Test
    void returnsPartialContainerDetailWhenOptionalHistoryIsMissing() {
        FleetReadModelStore store = new FleetReadModelStore();
        store.apply(new RiskStateTransition("transition-2", "CONT-RISK-ONLY", RiskLevel.SAFE, RiskLevel.WARNING,
                RiskStateTransition.TransitionReason.RUL_BREACH, Instant.parse("2026-06-10T13:00:00Z"), "prediction-2"));
        AggregationService service = new AggregationService(
                store,
                containerId -> {
                    throw notFound();
                },
                containerId -> {
                    throw notFound();
                },
                new MissingNotificationClient(),
                (containerId, window) -> {
                    throw notFound();
                },
                new MissingAgentClient()
        );

        var detail = service.detail("CONT-RISK-ONLY");

        assertThat(detail.containerId()).isEqualTo("CONT-RISK-ONLY");
        assertThat(detail.fleetState().riskLevel()).isEqualTo(RiskLevel.WARNING);
        assertThat(detail.fleetState().riskUpdatedAt()).isEqualTo(Instant.parse("2026-06-10T13:00:00Z"));
        assertThat(detail.ontology()).isNull();
        assertThat(detail.risk()).isNull();
        assertThat(detail.openAlerts()).isEmpty();
        assertThat(detail.auditLineage()).isNull();
        assertThat(detail.agentStatus()).isNull();
    }

    private JsonNode json(String content) {
        try {
            return mapper.readTree(content);
        } catch (Exception ex) {
            throw new IllegalArgumentException(ex);
        }
    }

    private static WebClientResponseException notFound() {
        return WebClientResponseException.NotFound.create(404, "Not Found", null, null, null);
    }

    private static class FakeNotificationClient implements NotificationClient {
        @Override
        public List<AlertView> openAlerts() {
            return List.of(new AlertView("alert-1", "source-1", "CONT-1", RiskLevel.CRITICAL,
                    "OPEN", "critical risk", Instant.parse("2026-06-10T12:00:00Z")));
        }

        @Override
        public AlertView acknowledge(String alertId) {
            throw new AssertionError("unused fake method");
        }

        @Override
        public AlertView snooze(String alertId, SnoozeRequest request) {
            throw new AssertionError("unused fake method");
        }
    }

    private static class MissingNotificationClient implements NotificationClient {
        @Override
        public List<AlertView> openAlerts() {
            throw notFound();
        }

        @Override
        public AlertView acknowledge(String alertId) {
            throw new AssertionError("unused fake method");
        }

        @Override
        public AlertView snooze(String alertId, SnoozeRequest request) {
            throw new AssertionError("unused fake method");
        }
    }

    private static class FakeAgentClient implements AgentClient {
        @Override
        public AgentStatusView status() {
            return new AgentStatusView(true, List.of());
        }

        @Override
        public JsonNode decisions(MultiValueMap<String, String> queryParams) {
            throw new AssertionError("unused fake method");
        }

        @Override
        public Object setKillSwitch(KillSwitchRequest request) {
            throw new AssertionError("unused fake method");
        }

        @Override
        public Object approve(String decisionId) {
            throw new AssertionError("unused fake method");
        }

        @Override
        public Object reject(String decisionId) {
            throw new AssertionError("unused fake method");
        }
    }

    private static class MissingAgentClient implements AgentClient {
        @Override
        public AgentStatusView status() {
            throw notFound();
        }

        @Override
        public JsonNode decisions(MultiValueMap<String, String> queryParams) {
            throw new AssertionError("unused fake method");
        }

        @Override
        public Object setKillSwitch(KillSwitchRequest request) {
            throw new AssertionError("unused fake method");
        }

        @Override
        public Object approve(String decisionId) {
            throw new AssertionError("unused fake method");
        }

        @Override
        public Object reject(String decisionId) {
            throw new AssertionError("unused fake method");
        }
    }
}
