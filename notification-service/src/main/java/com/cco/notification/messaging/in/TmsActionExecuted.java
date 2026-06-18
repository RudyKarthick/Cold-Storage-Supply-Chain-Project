package com.cco.notification.messaging.in;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

// TODO: Promote this shape to libs/cco-events when tms-integration-service is built.
@JsonIgnoreProperties(ignoreUnknown = true)
public record TmsActionExecuted(
        String actionId,
        String containerId,
        String carrierId,
        String action,
        String status,
        Instant occurredAt
) {
}
