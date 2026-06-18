package com.cco.bff.api.dto;

import com.cco.events.common.RiskLevel;

import java.time.Instant;

public record AlertView(
        String alertId,
        String sourceEventId,
        String containerId,
        RiskLevel severity,
        String lifecycle,
        String reason,
        Instant createdAt
) {
}
