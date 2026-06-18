package com.cco.audit.api.dto;

import com.cco.audit.domain.model.AuditEventType;
import com.cco.audit.domain.model.AuditRecord;

import java.time.Instant;
import java.util.List;

public record LineageView(List<Entry> records) {

    public static LineageView from(List<AuditRecord> records) {
        return new LineageView(records.stream().map(Entry::from).toList());
    }

    public record Entry(
            long sequenceNumber,
            String eventId,
            AuditEventType eventType,
            String containerId,
            String batchId,
            Instant eventTimestamp,
            String payloadJson,
            String previousHash,
            String hash
    ) {
        static Entry from(AuditRecord record) {
            return new Entry(
                    record.sequenceNumber(),
                    record.eventId(),
                    record.eventType(),
                    record.containerId(),
                    record.batchId(),
                    record.eventTimestamp(),
                    record.payloadJson(),
                    record.previousHash(),
                    record.hash()
            );
        }
    }
}
