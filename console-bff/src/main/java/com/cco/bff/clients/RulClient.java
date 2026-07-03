package com.cco.bff.clients;

import com.fasterxml.jackson.databind.JsonNode;

public interface RulClient {
    JsonNode modelHealth();

    default JsonNode v3PredictionInfer(JsonNode request) {
        throw new UnsupportedOperationException("V3 prediction inference is not implemented by this RUL client.");
    }
}
