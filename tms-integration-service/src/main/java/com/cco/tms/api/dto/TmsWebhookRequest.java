package com.cco.tms.api.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record TmsWebhookRequest(
        @NotBlank String webhookId,
        @NotBlank String containerId,
        String carrierId,
        @NotBlank String eventType,
        Map<String, Object> payload
) {
}
