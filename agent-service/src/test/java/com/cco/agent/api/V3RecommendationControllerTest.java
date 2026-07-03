package com.cco.agent.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class V3RecommendationControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new V3RecommendationController(new ObjectMapper()))
                .build();
    }

    @Test
    void successfulAdvisoryRecommendation() throws Exception {
        mockMvc.perform(post("/v3/decision-intelligence/recommendations")
                        .contentType("application/json")
                        .content(samplePayload()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.advisoryOnly").value(true))
                .andExpect(jsonPath("$.executable").value(false))
                .andExpect(jsonPath("$.metadata.actionsExecuted").value(false))
                .andExpect(jsonPath("$.metadata.auditSeparationPreserved").value(true))
                .andExpect(jsonPath("$.metadata.auditRecordType").value("ADVISORY_RECOMMENDATION_METADATA_ONLY"))
                .andExpect(jsonPath("$.recommendations[0].ranking.rank").value(1))
                .andExpect(jsonPath("$.recommendations[0].advisoryOnly").value(true))
                .andExpect(jsonPath("$.recommendations[0].executable").value(false))
                .andExpect(jsonPath("$.recommendations[0].policyFactors").isArray())
                .andExpect(jsonPath("$.warning").value("V3 recommendations are advisory only and do not trigger live actions."));
    }

    @Test
    void guardrailBlockedRecommendationRemainsNonExecutable() throws Exception {
        mockMvc.perform(post("/v3/decision-intelligence/recommendations")
                        .contentType("application/json")
                        .content("""
                                {
                                  "contextId":"ctx-blocked",
                                  "containerId":"container-1",
                                  "riskStateSummary":{"severity":"CRITICAL"},
                                  "domainContextSummary":{"contextAvailable":true,"customerPriority":"HIGH","slaAtRisk":true},
                                  "commoditySensitivity":"HIGH",
                                  "guardrailStatus":"ALLOWED",
                                  "hitlRequired":true,
                                  "recommendationOptions":[
                                    {
                                      "optionId":"blocked",
                                      "actionType":"REROUTE_REQUEST",
                                      "actionLabel":"Request reroute",
                                      "operationalCostCategory":"LOW",
                                      "feasibilityStatus":"BLOCKED",
                                      "guardrailStatus":"BLOCKED",
                                      "requiresHumanApproval":true,
                                      "advisoryOnly":true
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations[0].guardrailStatus").value("BLOCKED"))
                .andExpect(jsonPath("$.recommendations[0].executable").value(false))
                .andExpect(jsonPath("$.recommendations[0].limitations").isArray())
                .andExpect(jsonPath("$.recommendations[0].explanation").value(org.hamcrest.Matchers.containsString("non-executable")));
    }

    @Test
    void hitlShownForPharmaPolicy() throws Exception {
        mockMvc.perform(post("/v3/decision-intelligence/recommendations")
                        .contentType("application/json")
                        .content("""
                                {
                                  "contextId":"ctx-pharma",
                                  "containerId":"container-1",
                                  "domainContextSummary":{"contextAvailable":true,"customerPriority":"STANDARD","summary":"Pharmaceutical shipment"},
                                  "shipmentContextSummary":{"shipmentId":"shipment-1","customerId":"customer-1","slaPolicyId":"sla-pharma"},
                                  "riskStateSummary":{"severity":"WARNING"},
                                  "commoditySensitivity":"HIGH"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations[0].requiresHumanApproval").value(true))
                .andExpect(jsonPath("$.recommendations[0].policyFactors").value(org.hamcrest.Matchers.hasItem("business policy pharma-hitl-required")));
    }

    @Test
    void invalidPayloadHandledCleanly() throws Exception {
        mockMvc.perform(post("/v3/decision-intelligence/recommendations")
                        .contentType("application/json")
                        .content("[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_recommendation_request"))
                .andExpect(jsonPath("$.advisoryOnly").value(true))
                .andExpect(jsonPath("$.executable").value(false));
    }

    @Test
    void noExecutionCanBeImplied() throws Exception {
        mockMvc.perform(post("/v3/decision-intelligence/recommendations")
                        .contentType("application/json")
                        .content("""
                                {
                                  "contextId":"ctx-execute",
                                  "containerId":"container-1",
                                  "recommendationOptions":[
                                    {
                                      "optionId":"execute",
                                      "actionType":"EXECUTE_ACTION",
                                      "actionLabel":"Execute action",
                                      "operationalCostCategory":"LOW",
                                      "feasibilityStatus":"FEASIBLE",
                                      "guardrailStatus":"ALLOWED",
                                      "requiresHumanApproval":true,
                                      "advisoryOnly":true
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("must not imply action execution")))
                .andExpect(jsonPath("$.executable").value(false));
    }

    private String samplePayload() {
        return """
                {
                  "contextId":"ctx-demo",
                  "containerId":"container-demo",
                  "predictionSummary":{"evidenceAvailable":true,"maxPredictionScore":0.82,"confidence":0.76},
                  "domainContextSummary":{"contextAvailable":true,"customerPriority":"HIGH","slaAtRisk":true,"summary":"High-priority pharmaceutical shipment"},
                  "riskStateSummary":{"severity":"CRITICAL","summary":"Critical cold-chain risk"},
                  "shipmentContextSummary":{"shipmentId":"shipment-1","customerId":"customer-1","slaPolicyId":"sla-pharma"},
                  "commoditySensitivity":"HIGH",
                  "operationalConstraints":{"refrigerationCapacityAvailable":true,"operatorCapacityAvailable":true},
                  "guardrailStatus":"ALLOWED",
                  "hitlRequired":true
                }
                """;
    }
}
