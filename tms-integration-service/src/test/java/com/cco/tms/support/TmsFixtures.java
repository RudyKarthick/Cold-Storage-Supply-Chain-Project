package com.cco.tms.support;

import com.cco.events.tms.AgentActionProposed;
import com.cco.tms.api.dto.TmsWebhookRequest;

import java.time.Instant;
import java.util.Map;

public final class TmsFixtures {

    private TmsFixtures() {
    }

    public static AgentActionProposed expediteAction(String idempotencyKey) {
        return new AgentActionProposed(
                "act-" + idempotencyKey,
                idempotencyKey,
                "container-1",
                "carrier-1",
                "EXPEDITE",
                5,
                2,
                null,
                "cold chain risk is increasing",
                Instant.parse("2026-06-13T00:00:00Z"),
                Map.of("riskLevel", "WARNING")
        );
    }

    public static AgentActionProposed cancelAction(String idempotencyKey) {
        return new AgentActionProposed(
                "act-" + idempotencyKey,
                idempotencyKey,
                "container-1",
                "carrier-1",
                "CANCEL",
                5,
                1,
                null,
                "not allowlisted",
                Instant.parse("2026-06-13T00:00:00Z"),
                Map.of()
        );
    }

    public static TmsWebhookRequest webhook(String webhookId) {
        return new TmsWebhookRequest(
                webhookId,
                "container-1",
                "carrier-1",
                "SLOT_ACCEPTED",
                Map.of("slot", "08:00")
        );
    }
}
