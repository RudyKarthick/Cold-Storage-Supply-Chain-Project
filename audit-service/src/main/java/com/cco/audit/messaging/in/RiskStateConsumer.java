package com.cco.audit.messaging.in;

import com.cco.audit.domain.model.AuditEventType;
import com.cco.audit.domain.model.IncomingAuditEvent;
import com.cco.audit.domain.service.AuditIngestService;
import com.cco.events.risk.RiskStateTransition;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class RiskStateConsumer {

    private final AuditIngestService ingestService;

    public RiskStateConsumer(AuditIngestService ingestService) {
        this.ingestService = ingestService;
    }

    @KafkaListener(
            id = "auditRiskStateConsumer",
            topics = "${cco.audit.topics.risk-state}",
            containerFactory = "riskStateKafkaListenerContainerFactory"
    )
    public void consume(RiskStateTransition event) {
        ingestService.ingest(new IncomingAuditEvent(
                event.transitionId(),
                AuditEventType.RISK_STATE,
                event.containerId(),
                null,
                event.occurredAt() == null ? Instant.now() : event.occurredAt(),
                event
        ));
    }
}
