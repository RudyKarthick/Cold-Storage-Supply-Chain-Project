package com.cco.bff.api;

import com.cco.bff.clients.RulClient;
import com.cco.bff.clients.RulServiceException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class V3PredictionControllerTest {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final FakeRulClient rulClient = new FakeRulClient(objectMapper);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new V3PredictionController(rulClient, objectMapper))
                .build();
    }

    @Test
    void predictionProxySuccessPreservesWarningsAndExplanations() throws Exception {
        mockMvc.perform(post("/api/bff/v3/predictions/infer")
                        .contentType("application/json")
                        .content("""
                                {"features":{"temperature_rolling_mean_c":5.5},"time_horizon_hours":24}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fixtureBacked").value(true))
                .andExpect(jsonPath("$.productionData").value(false))
                .andExpect(jsonPath("$.runtimeServing").value(true))
                .andExpect(jsonPath("$.metadata.trainingData").value("synthetic"))
                .andExpect(jsonPath("$.predictionTargets.temperature_excursion_probability.predictionScore").value(0.5))
                .andExpect(jsonPath("$.predictionTargets.temperature_excursion_probability.explanation.summary").exists())
                .andExpect(jsonPath("$.predictionTargets.temperature_excursion_probability.explanation.topSignals[0].feature")
                        .value("temperature_rolling_mean_c"))
                .andExpect(jsonPath("$.warning").value("Baseline synthetic reference inference only. Not production ML and not wired into decisions."));
    }

    @Test
    void disabledResponseIsForwardedAsCleanInactiveResponse() throws Exception {
        rulClient.disabled = true;

        mockMvc.perform(post("/api/bff/v3/predictions/infer")
                        .contentType("application/json")
                        .content("{\"features\":{}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.fallback.reason").value("v3_prediction_disabled"))
                .andExpect(jsonPath("$.runtimeServing").value(false));
    }

    @Test
    void invalidPayloadErrorIsPropagatedCleanly() throws Exception {
        rulClient.invalidPayload = true;

        mockMvc.perform(post("/api/bff/v3/predictions/infer")
                        .contentType("application/json")
                        .content("{\"features\":[\"bad\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("invalid payload"));
    }

    @Test
    void rulUnavailableReturnsCleanUnavailableResponse() throws Exception {
        rulClient.unavailable = true;

        mockMvc.perform(post("/api/bff/v3/predictions/infer")
                        .contentType("application/json")
                        .content("{\"features\":{}}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("rul_unavailable"))
                .andExpect(jsonPath("$.message").value("RUL service V3 prediction inference is unavailable."))
                .andExpect(jsonPath("$.metadata.productionData").value(false))
                .andExpect(jsonPath("$.metadata.trainingData").value("synthetic"))
                .andExpect(jsonPath("$.runtimeServing").value(false));
    }

    private static final class FakeRulClient implements RulClient {
        private final ObjectMapper objectMapper;
        private boolean disabled;
        private boolean unavailable;
        private boolean invalidPayload;

        private FakeRulClient(ObjectMapper objectMapper) {
            this.objectMapper = objectMapper;
        }

        @Override
        public JsonNode modelHealth() {
            return objectMapper.createObjectNode();
        }

        @Override
        public JsonNode v3PredictionInfer(JsonNode request) {
            if (unavailable) {
                throw new IllegalStateException("rul unavailable");
            }
            if (invalidPayload) {
                ObjectNode body = objectMapper.createObjectNode().put("detail", "invalid payload");
                throw new RulServiceException(HttpStatus.BAD_REQUEST, body);
            }
            if (disabled) {
                ObjectNode response = objectMapper.createObjectNode()
                        .put("active", false)
                        .put("enabled", false)
                        .put("runtimeServing", false)
                        .put("warning", "V3 prediction inference is inactive; deterministic runtime behavior remains unchanged.");
                response.set("predictionTargets", objectMapper.createObjectNode());
                response.set("fallback", objectMapper.createObjectNode()
                        .put("active", true)
                        .put("reason", "v3_prediction_disabled"));
                return response;
            }
            ObjectNode target = objectMapper.createObjectNode()
                    .put("predictionScore", 0.5)
                    .put("confidence", 0.6);
            target.set("explanation", objectMapper.createObjectNode()
                    .put("summary", "temperature_excursion_probability is 0.500")
                    .set("topSignals", objectMapper.createArrayNode()
                            .add(objectMapper.createObjectNode()
                                    .put("feature", "temperature_rolling_mean_c")
                                    .put("value", 5.5))));
            ObjectNode targets = objectMapper.createObjectNode();
            targets.set("temperature_excursion_probability", target);
            ObjectNode response = objectMapper.createObjectNode()
                    .put("active", true)
                    .put("enabled", true)
                    .put("fixtureBacked", true)
                    .put("productionData", false)
                    .put("runtimeServing", true)
                    .put("warning", "Baseline synthetic reference inference only. Not production ML and not wired into decisions.");
            response.set("metadata", objectMapper.createObjectNode()
                    .put("fixtureBacked", true)
                    .put("productionData", false)
                    .put("trainingData", "synthetic")
                    .put("runtimeServing", true));
            response.set("predictionTargets", targets);
            return response;
        }
    }
}
