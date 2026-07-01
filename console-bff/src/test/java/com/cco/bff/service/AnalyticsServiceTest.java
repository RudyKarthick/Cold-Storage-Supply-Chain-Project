package com.cco.bff.service;

import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.KillSwitchRequest;
import com.cco.bff.clients.AgentClient;
import com.cco.bff.clients.OntologyClient;
import com.cco.bff.clients.RulClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.util.MultiValueMap;

import static org.assertj.core.api.Assertions.assertThat;

class AnalyticsServiceTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void aggregatesDecisionKpisAndRulModelHealth() throws Exception {
        JsonNode rulHealth = json("""
                {
                  "model_loading_enabled": false,
                  "deterministic_fallback": {"active": true}
                }
                """);
        AnalyticsService service = new AnalyticsService(
                new FakeAgentClient(json("""
                        {
                          "items": [
                            {"outcome": "PROPOSED", "source": "DETERMINISTIC", "humanApprovalRequired": true},
                            {"outcome": "SUPPRESSED", "source": "GUARDRAIL", "humanApprovalRequired": false},
                            {"outcome": "PROPOSED", "source": "DETERMINISTIC", "humanApprovalRequired": false}
                          ],
                          "totalItems": 3
                        }
                        """)),
                () -> rulHealth,
                new MissingOntologyClient()
        );

        var summary = service.summary();

        assertThat(summary.totalDecisions()).isEqualTo(3);
        assertThat(summary.decisionsByOutcome()).containsEntry("PROPOSED", 2L);
        assertThat(summary.decisionsByOutcome()).containsEntry("SUPPRESSED", 1L);
        assertThat(summary.decisionsBySource()).containsEntry("DETERMINISTIC", 2L);
        assertThat(summary.humanApprovalRequiredCount()).isEqualTo(1);
        assertThat(summary.rulModelHealth().path("model_loading_enabled").asBoolean()).isFalse();
        assertThat(summary.ontologyEnrichment().status()).isEqualTo("REQUIRES_DECISION_TO_ONTOLOGY_LINKAGE");
    }

    @Test
    void returnsNullRulHealthWhenRulServiceIsUnavailable() throws Exception {
        AnalyticsService service = new AnalyticsService(
                new FakeAgentClient(json("{\"items\":[],\"totalItems\":0}")),
                () -> {
                    throw new IllegalStateException("rul unavailable");
                },
                new MissingOntologyClient()
        );

        var summary = service.summary();

        assertThat(summary.totalDecisions()).isZero();
        assertThat(summary.rulModelHealth()).isNull();
    }

    @Test
    void enrichesLinkedDecisionsWithOntologyMetadata() throws Exception {
        AnalyticsService service = new AnalyticsService(
                new FakeAgentClient(json("""
                        {
                          "items": [
                            {
                              "outcome": "PROPOSED",
                              "source": "DETERMINISTIC",
                              "customerId": "customer-hospital-1",
                              "laneId": "lane-sfo-lax",
                              "facilityId": "fac-sfo-cold-1",
                              "warehouseId": "wh-sfo-chilled"
                            },
                            {
                              "outcome": "SUPPRESSED",
                              "source": "GUARDRAIL",
                              "customerId": "customer-hospital-1",
                              "slaPolicyId": "sla-pharma-critical",
                              "transportLaneId": "lane-sfo-lax"
                            }
                          ],
                          "totalItems": 2
                        }
                        """)),
                () -> null,
                new FakeOntologyClient(mapper)
        );

        var enrichment = service.summary().ontologyEnrichment();

        assertThat(enrichment.status()).isEqualTo("AVAILABLE_DATA");
        assertThat(enrichment.decisionsByCustomerPriority()).containsEntry("CRITICAL", 2L);
        assertThat(enrichment.decisionsBySlaPolicy())
                .containsEntry("sla-pharma-critical - Critical Pharma SLA", 2L);
        assertThat(enrichment.decisionsByTransportLane()).containsEntry("lane-sfo-lax - TRUCK", 2L);
        assertThat(enrichment.decisionsByFacility()).containsEntry("fac-sfo-cold-1 - San Francisco Cold Hub", 1L);
        assertThat(enrichment.decisionsByWarehouse()).containsEntry("wh-sfo-chilled - SFO Chilled Zone", 1L);
    }

    @Test
    void reportsOntologyUnavailableWhenLinkedDecisionCannotBeEnriched() throws Exception {
        AnalyticsService service = new AnalyticsService(
                new FakeAgentClient(json("""
                        {
                          "items": [
                            {"outcome": "PROPOSED", "source": "DETERMINISTIC", "customerId": "customer-hospital-1"}
                          ],
                          "totalItems": 1
                        }
                        """)),
                () -> null,
                new MissingOntologyClient()
        );

        var enrichment = service.summary().ontologyEnrichment();

        assertThat(enrichment.status()).isEqualTo("NOT_AVAILABLE");
        assertThat(enrichment.decisionsByCustomerPriority()).isEmpty();
        assertThat(enrichment.limitation()).contains("unavailable");
    }

    @Test
    void reportsMissingLinkageWithoutCallingOntology() throws Exception {
        TrackingOntologyClient ontologyClient = new TrackingOntologyClient();
        AnalyticsService service = new AnalyticsService(
                new FakeAgentClient(json("""
                        {
                          "items": [
                            {"outcome": "PROPOSED", "source": "DETERMINISTIC", "containerId": "container-1"}
                          ],
                          "totalItems": 1
                        }
                        """)),
                () -> null,
                ontologyClient
        );

        var enrichment = service.summary().ontologyEnrichment();

        assertThat(enrichment.status()).isEqualTo("REQUIRES_DECISION_TO_ONTOLOGY_LINKAGE");
        assertThat(enrichment.decisionsBySlaPolicy()).isEmpty();
        assertThat(ontologyClient.called).isFalse();
    }

    private JsonNode json(String content) throws Exception {
        return mapper.readTree(content);
    }

    private static class FakeAgentClient implements AgentClient {
        private final JsonNode decisions;

        FakeAgentClient(JsonNode decisions) {
            this.decisions = decisions;
        }

        @Override
        public AgentStatusView status() {
            return new AgentStatusView(false, java.util.List.of());
        }

        @Override
        public JsonNode decisions(MultiValueMap<String, String> queryParams) {
            assertThat(queryParams.getFirst("page")).isEqualTo("0");
            assertThat(queryParams.getFirst("size")).isEqualTo("1000");
            return decisions;
        }

        @Override
        public Object setKillSwitch(KillSwitchRequest request) {
            throw new AssertionError("unused");
        }

        @Override
        public Object approve(String decisionId) {
            throw new AssertionError("unused");
        }

        @Override
        public Object reject(String decisionId) {
            throw new AssertionError("unused");
        }
    }

    private static class FakeOntologyClient implements OntologyClient {
        private final ObjectMapper mapper;

        FakeOntologyClient(ObjectMapper mapper) {
            this.mapper = mapper;
        }

        @Override
        public JsonNode graph(String containerId) {
            throw new AssertionError("unused fake method");
        }

        @Override
        public JsonNode customerPriority(String customerId) {
            return object("{\"customerId\":\"" + customerId + "\",\"priority\":\"CRITICAL\"}");
        }

        @Override
        public JsonNode customerSlaPolicy(String customerId) {
            return object("{\"policyId\":\"sla-pharma-critical\",\"name\":\"Critical Pharma SLA\"}");
        }

        @Override
        public JsonNode slaPolicy(String policyId) {
            return object("{\"policyId\":\"" + policyId + "\",\"name\":\"Critical Pharma SLA\"}");
        }

        @Override
        public JsonNode lane(String laneId) {
            return object("{\"laneId\":\"" + laneId + "\",\"mode\":\"TRUCK\"}");
        }

        @Override
        public JsonNode facility(String facilityId) {
            return object("{\"facilityId\":\"" + facilityId + "\",\"name\":\"San Francisco Cold Hub\"}");
        }

        @Override
        public JsonNode warehouse(String warehouseId) {
            return object("{\"warehouseId\":\"" + warehouseId + "\",\"name\":\"SFO Chilled Zone\"}");
        }

        private JsonNode object(String json) {
            try {
                return mapper.readTree(json);
            } catch (Exception ex) {
                throw new IllegalArgumentException(ex);
            }
        }
    }

    private static class MissingOntologyClient implements OntologyClient {
        @Override
        public JsonNode graph(String containerId) {
            throw new AssertionError("unused fake method");
        }

        @Override
        public JsonNode customerPriority(String customerId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode customerSlaPolicy(String customerId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode slaPolicy(String policyId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode lane(String laneId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode facility(String facilityId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode warehouse(String warehouseId) {
            throw new IllegalStateException("ontology unavailable");
        }
    }

    private static class TrackingOntologyClient extends MissingOntologyClient {
        private boolean called;

        @Override
        public JsonNode customerPriority(String customerId) {
            called = true;
            return super.customerPriority(customerId);
        }
    }
}
