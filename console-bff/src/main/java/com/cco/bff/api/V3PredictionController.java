package com.cco.bff.api;

import com.cco.bff.clients.RulClient;
import com.cco.bff.clients.RulServiceException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bff/v3/predictions")
public class V3PredictionController {
    private final RulClient rulClient;
    private final ObjectMapper objectMapper;

    public V3PredictionController(RulClient rulClient, ObjectMapper objectMapper) {
        this.rulClient = rulClient;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/infer")
    public ResponseEntity<JsonNode> infer(@RequestBody JsonNode request) {
        try {
            return ResponseEntity.ok(rulClient.v3PredictionInfer(request));
        } catch (RulServiceException ex) {
            return ResponseEntity.status(ex.statusCode()).body(ex.body());
        } catch (RuntimeException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(unavailableResponse());
        }
    }

    private JsonNode unavailableResponse() {
        ObjectNode metadata = objectMapper.createObjectNode()
                .put("fixtureBacked", true)
                .put("productionData", false)
                .put("trainingData", "synthetic")
                .put("runtimeServing", false)
                .put("warning", "V3 prediction inference is synthetic baseline reference only.");
        ObjectNode response = objectMapper.createObjectNode()
                .put("active", false)
                .put("enabled", false)
                .put("error", "rul_unavailable")
                .put("message", "RUL service V3 prediction inference is unavailable.")
                .put("fixtureBacked", true)
                .put("productionData", false)
                .put("runtimeServing", false)
                .put("warning", "V3 prediction inference is unavailable; existing deterministic behavior remains unchanged.");
        response.set("predictionTargets", objectMapper.createObjectNode());
        response.set("metadata", metadata);
        return response;
    }
}
