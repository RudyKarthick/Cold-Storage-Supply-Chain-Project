package com.cco.bff.api.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public record AgentStatusView(boolean killSwitchEnabled, List<JsonNode> pendingApprovals) {
}
