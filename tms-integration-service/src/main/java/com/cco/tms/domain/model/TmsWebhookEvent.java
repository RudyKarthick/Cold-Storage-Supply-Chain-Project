package com.cco.tms.domain.model;

import java.time.Instant;
import java.util.Map;

public record TmsWebhookEvent(
        String webhookId,
        String containerId,
        String carrierId,
        String eventType,
        Map<String, Object> payload,
        Instant receivedAt
) {
}
