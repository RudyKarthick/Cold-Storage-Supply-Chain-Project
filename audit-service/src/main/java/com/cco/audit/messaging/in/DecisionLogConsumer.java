package com.cco.audit.messaging.in;

import com.cco.audit.domain.model.AuditEventType;
import com.cco.audit.domain.model.IncomingAuditEvent;
import com.cco.audit.domain.service.AuditIngestService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class DecisionLogConsumer {

    private final AuditIngestService ingestService;

    public DecisionLogConsumer(AuditIngestService ingestService) {
        this.ingestService = ingestService;
    }

    @KafkaListener(
            id = "auditDecisionLogConsumer",
            topics = "${cco.audit.topics.decision-log}",
            containerFactory = "auditJsonKafkaListenerContainerFactory"
    )
    public void consume(JsonNode payload) {
        ingestService.ingest(new IncomingAuditEvent(
                requiredText(payload, "decisionId"),
                AuditEventType.AGENT_DECISION,
                text(payload, "containerId"),
                text(payload, "batchId"),
                instant(payload, "decidedAt", "timestamp", "createdAt"),
                payload
        ));
    }

    private static String requiredText(JsonNode payload, String field) {
        String value = text(payload, field);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("missing required field " + field + " in agent decision payload");
        }
        return value;
    }

    private static String text(JsonNode payload, String field) {
        JsonNode value = payload.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static Instant instant(JsonNode payload, String... fields) {
        for (String field : fields) {
            String value = text(payload, field);
            if (value != null && !value.isBlank()) {
                return Instant.parse(value);
            }
        }
        return Instant.now();
    }
}
