package com.cco.bff.service;

import com.cco.bff.api.dto.AnalyticsSummaryView;
import com.cco.bff.api.dto.OntologyAnalyticsEnrichmentView;
import com.cco.bff.clients.AgentClient;
import com.cco.bff.clients.OntologyClient;
import com.cco.bff.clients.RulClient;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.Map;
import java.util.TreeMap;

@Service
public class AnalyticsService {

    private static final int DECISION_SAMPLE_SIZE = 1000;

    private final AgentClient agentClient;
    private final RulClient rulClient;
    private final OntologyClient ontologyClient;

    public AnalyticsService(AgentClient agentClient, RulClient rulClient, OntologyClient ontologyClient) {
        this.agentClient = agentClient;
        this.rulClient = rulClient;
        this.ontologyClient = ontologyClient;
    }

    public AnalyticsSummaryView summary() {
        JsonNode decisions = decisionPage();
        JsonNode items = decisions.path("items");
        long totalDecisions = decisions.path("totalItems").asLong(items.isArray() ? items.size() : 0);
        Map<String, Long> byOutcome = new TreeMap<>();
        Map<String, Long> bySource = new TreeMap<>();
        long hitl = 0;
        if (items.isArray()) {
            for (JsonNode item : items) {
                increment(byOutcome, text(item, "outcome", "UNKNOWN"));
                increment(bySource, text(item, "source", "UNKNOWN"));
                if (item.path("humanApprovalRequired").asBoolean(false)) {
                    hitl++;
                }
            }
        }
        return new AnalyticsSummaryView(
                totalDecisions,
                byOutcome,
                bySource,
                hitl,
                safeRulModelHealth(),
                ontologyEnrichment(items),
                "agent_decision_first_page_size_" + DECISION_SAMPLE_SIZE
        );
    }

    private OntologyAnalyticsEnrichmentView ontologyEnrichment(JsonNode items) {
        Map<String, Long> byCustomerPriority = new TreeMap<>();
        Map<String, Long> bySlaPolicy = new TreeMap<>();
        Map<String, Long> byLane = new TreeMap<>();
        Map<String, Long> byFacility = new TreeMap<>();
        Map<String, Long> byWarehouse = new TreeMap<>();
        boolean hasLinkage = false;
        boolean ontologyUnavailable = false;
        if (items.isArray()) {
            for (JsonNode item : items) {
                String customerId = textOrNull(item, "customerId");
                String slaPolicyId = textOrNull(item, "slaPolicyId");
                String laneId = firstTextOrNull(item, "laneId", "transportLaneId");
                String facilityId = textOrNull(item, "facilityId");
                String warehouseId = textOrNull(item, "warehouseId");

                hasLinkage = hasLinkage || customerId != null || slaPolicyId != null || laneId != null
                        || facilityId != null || warehouseId != null;
                if (customerId != null) {
                    JsonNode priority = safeOntology(() -> ontologyClient.customerPriority(customerId));
                    if (priority == null) {
                        ontologyUnavailable = true;
                    } else {
                        incrementIfPresent(byCustomerPriority, priority.path("priority").asText(null));
                    }
                    if (slaPolicyId == null) {
                        JsonNode customerSla = safeOntology(() -> ontologyClient.customerSlaPolicy(customerId));
                        if (customerSla == null) {
                            ontologyUnavailable = true;
                        } else {
                            incrementIfPresent(bySlaPolicy, label(customerSla, "policyId", "name"));
                        }
                    }
                }
                if (slaPolicyId != null) {
                    JsonNode sla = safeOntology(() -> ontologyClient.slaPolicy(slaPolicyId));
                    if (sla == null) {
                        ontologyUnavailable = true;
                    } else {
                        incrementIfPresent(bySlaPolicy, label(sla, "policyId", "name"));
                    }
                }
                if (laneId != null) {
                    JsonNode lane = safeOntology(() -> ontologyClient.lane(laneId));
                    if (lane == null) {
                        ontologyUnavailable = true;
                    } else {
                        incrementIfPresent(byLane, label(lane, "laneId", "mode"));
                    }
                }
                if (facilityId != null) {
                    JsonNode facility = safeOntology(() -> ontologyClient.facility(facilityId));
                    if (facility == null) {
                        ontologyUnavailable = true;
                    } else {
                        incrementIfPresent(byFacility, label(facility, "facilityId", "name"));
                    }
                }
                if (warehouseId != null) {
                    JsonNode warehouse = safeOntology(() -> ontologyClient.warehouse(warehouseId));
                    if (warehouse == null) {
                        ontologyUnavailable = true;
                    } else {
                        incrementIfPresent(byWarehouse, label(warehouse, "warehouseId", "name"));
                    }
                }
            }
        }
        if (!hasLinkage) {
            return new OntologyAnalyticsEnrichmentView(
                    byCustomerPriority,
                    bySlaPolicy,
                    byLane,
                    byFacility,
                    byWarehouse,
                    "REQUIRES_DECISION_TO_ONTOLOGY_LINKAGE",
                    "Decision records do not expose customerId, slaPolicyId, laneId, facilityId, or warehouseId yet."
            );
        }
        if (ontologyUnavailable && byCustomerPriority.isEmpty() && bySlaPolicy.isEmpty() && byLane.isEmpty()
                && byFacility.isEmpty() && byWarehouse.isEmpty()) {
            return new OntologyAnalyticsEnrichmentView(
                    byCustomerPriority,
                    bySlaPolicy,
                    byLane,
                    byFacility,
                    byWarehouse,
                    "NOT_AVAILABLE",
                    "Ontology/business-rule lookup was unavailable or returned no matching metadata."
            );
        }
        return new OntologyAnalyticsEnrichmentView(
                byCustomerPriority,
                bySlaPolicy,
                byLane,
                byFacility,
                byWarehouse,
                ontologyUnavailable ? "PARTIAL_AVAILABLE_DATA" : "AVAILABLE_DATA",
                ontologyUnavailable
                        ? "Some linked decision records could not be enriched from ontology/business-rule metadata."
                        : "Decision records with explicit ontology linkage fields were enriched from read-only metadata."
        );
    }

    private JsonNode decisionPage() {
        var params = new LinkedMultiValueMap<String, String>();
        params.add("page", "0");
        params.add("size", String.valueOf(DECISION_SAMPLE_SIZE));
        JsonNode response = agentClient.decisions(params);
        return response == null ? com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode() : response;
    }

    private JsonNode safeRulModelHealth() {
        try {
            return rulClient.modelHealth();
        } catch (WebClientResponseException.NotFound ex) {
            return null;
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private JsonNode safeOntology(OntologyCall call) {
        try {
            return call.get();
        } catch (WebClientResponseException.NotFound ex) {
            return null;
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static String text(JsonNode node, String field, String fallback) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull() || value.asText().isBlank()) {
            return fallback;
        }
        return value.asText();
    }

    private static String textOrNull(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull() || value.asText().isBlank()) {
            return null;
        }
        return value.asText();
    }

    private static String firstTextOrNull(JsonNode node, String... fields) {
        for (String field : fields) {
            String value = textOrNull(node, field);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static String label(JsonNode node, String idField, String nameField) {
        String id = textOrNull(node, idField);
        String name = textOrNull(node, nameField);
        if (id == null) {
            return name;
        }
        if (name == null) {
            return id;
        }
        return id + " - " + name;
    }

    private static void incrementIfPresent(Map<String, Long> values, String key) {
        if (key != null && !key.isBlank()) {
            increment(values, key);
        }
    }

    private static void increment(Map<String, Long> values, String key) {
        values.merge(key, 1L, Long::sum);
    }

    @FunctionalInterface
    private interface OntologyCall {
        JsonNode get();
    }
}
