package com.cco.audit.messaging.in;

import com.cco.audit.domain.model.AuditEventType;
import com.cco.audit.domain.model.IncomingAuditEvent;
import com.cco.audit.domain.service.AuditIngestService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class NotificationConsumer {

    private final AuditIngestService ingestService;

    public NotificationConsumer(AuditIngestService ingestService) {
        this.ingestService = ingestService;
    }

    @KafkaListener(
            id = "auditNotificationConsumer",
            topics = "${cco.audit.topics.notifications-outbound}",
            containerFactory = "auditJsonKafkaListenerContainerFactory"
    )
    public void consume(JsonNode payload) {
        ingestService.ingest(new IncomingAuditEvent(
                eventId(payload),
                AuditEventType.NOTIFICATION,
                text(payload, "containerId"),
                text(payload, "batchId"),
                instant(payload, "createdAt", "deliveredAt", "timestamp"),
                payload
        ));
    }

    private static String eventId(JsonNode payload) {
        String id = firstText(payload, "notificationId", "alertId", "receiptId", "sourceEventId");
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("missing notification id");
        }
        return id;
    }

    private static String firstText(JsonNode payload, String... fields) {
        for (String field : fields) {
            String value = text(payload, field);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static String text(JsonNode payload, String field) {
        JsonNode value = payload.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static Instant instant(JsonNode payload, String... fields) {
        String value = firstText(payload, fields);
        return value == null ? Instant.now() : Instant.parse(value);
    }
}
