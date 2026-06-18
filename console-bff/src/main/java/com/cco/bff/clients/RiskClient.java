package com.cco.bff.clients;

import com.fasterxml.jackson.databind.JsonNode;

public interface RiskClient {
    JsonNode currentRisk(String containerId);
}
