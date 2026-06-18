package com.cco.audit.domain.service;

import com.cco.audit.config.AuditProperties;
import com.cco.audit.domain.model.AuditRecord;
import com.cco.audit.domain.model.IncomingAuditEvent;
import com.cco.audit.domain.port.AuditStorePort;
import com.cco.audit.domain.port.IngestIdempotencyPort;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuditIngestService {

    private final AuditStorePort store;
    private final IngestIdempotencyPort idempotency;
    private final ObjectMapper canonicalObjectMapper;
    private final AuditProperties properties;

    public AuditIngestService(AuditStorePort store,
                              IngestIdempotencyPort idempotency,
                              ObjectMapper canonicalObjectMapper,
                              AuditProperties properties) {
        this.store = store;
        this.idempotency = idempotency;
        this.canonicalObjectMapper = canonicalObjectMapper;
        this.properties = properties;
    }

    @Transactional
    public Optional<AuditRecord> ingest(IncomingAuditEvent event) {
        if (idempotency.seen(event.eventId())) {
            return Optional.empty();
        }
        String payloadJson = canonicalJson(event.payload());
        AuditRecord appended = store.append(
                event.eventId(),
                event.eventType(),
                event.containerId(),
                event.batchId(),
                event.eventTimestamp(),
                payloadJson,
                properties.getGenesisHash()
        );
        return Optional.of(appended);
    }

    private String canonicalJson(Object payload) {
        try {
            return canonicalObjectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("audit payload is not JSON serializable", ex);
        }
    }
}
