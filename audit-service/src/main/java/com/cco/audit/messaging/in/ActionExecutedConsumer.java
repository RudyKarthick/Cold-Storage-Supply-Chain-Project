package com.cco.audit.messaging.in;

import com.cco.audit.domain.model.AuditEventType;
import com.cco.audit.domain.model.IncomingAuditEvent;
import com.cco.audit.domain.service.AuditIngestService;
import com.cco.events.tms.TmsActionExecuted;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class ActionExecutedConsumer {

    private final AuditIngestService ingestService;

    public ActionExecutedConsumer(AuditIngestService ingestService) {
        this.ingestService = ingestService;
    }

    @KafkaListener(
            id = "auditActionExecutedConsumer",
            topics = "${cco.audit.topics.tms-actions-executed}",
            containerFactory = "actionExecutedKafkaListenerContainerFactory"
    )
    public void consume(TmsActionExecuted event) {
        String eventId = event.actionId() == null || event.actionId().isBlank()
                ? event.idempotencyKey()
                : event.actionId();
        ingestService.ingest(new IncomingAuditEvent(
                eventId,
                AuditEventType.TMS_ACTION,
                event.containerId(),
                null,
                event.occurredAt() == null ? Instant.now() : event.occurredAt(),
                event
        ));
    }
}
