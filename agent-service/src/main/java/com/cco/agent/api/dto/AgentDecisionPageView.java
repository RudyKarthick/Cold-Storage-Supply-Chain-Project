package com.cco.agent.api.dto;

import java.util.List;

public record AgentDecisionPageView(
        List<AgentDecisionView> items,
        int page,
        int size,
        long totalItems,
        int totalPages
) {
}
