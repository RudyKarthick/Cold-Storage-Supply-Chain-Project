package com.cco.audit.domain.port;

import com.cco.audit.domain.model.AuditRecord;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AuditStorePort {

    AuditRecord append(String eventId,
                       com.cco.audit.domain.model.AuditEventType eventType,
                       String containerId,
                       String batchId,
                       Instant eventTimestamp,
                       String payloadJson,
                       String genesisHash);

    Optional<AuditRecord> findByEventId(String eventId);

    List<AuditRecord> readAllOrdered();

    List<AuditRecord> readLineage(String containerId, Instant from, Instant to);
}
