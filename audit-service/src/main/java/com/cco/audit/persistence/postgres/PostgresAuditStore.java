package com.cco.audit.persistence.postgres;

import com.cco.audit.domain.model.AuditEventType;
import com.cco.audit.domain.model.AuditRecord;
import com.cco.audit.domain.port.AuditStorePort;
import com.cco.audit.domain.port.IngestIdempotencyPort;
import com.cco.audit.domain.service.HashChain;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
public class PostgresAuditStore implements AuditStorePort, IngestIdempotencyPort {

    private final AuditRecordRepository repository;
    private final EntityManager entityManager;
    private final HashChain hashChain;

    public PostgresAuditStore(AuditRecordRepository repository, EntityManager entityManager, HashChain hashChain) {
        this.repository = repository;
        this.entityManager = entityManager;
        this.hashChain = hashChain;
    }

    @Override
    @Transactional
    public AuditRecord append(String eventId,
                              AuditEventType eventType,
                              String containerId,
                              String batchId,
                              Instant eventTimestamp,
                              String payloadJson,
                              String genesisHash) {
        entityManager.createNativeQuery("select pg_advisory_xact_lock(42012012)").getSingleResult();
        long sequence = ((Number) entityManager
                .createNativeQuery("select nextval('audit_chain_sequence')")
                .getSingleResult())
                .longValue();
        String previousHash = repository.findTopByOrderBySequenceNumberDesc()
                .map(AuditRecordEntity::getRecordHash)
                .orElse(genesisHash);
        AuditRecord record = hashChain.link(
                sequence,
                eventId,
                eventType,
                containerId,
                batchId,
                eventTimestamp,
                payloadJson,
                previousHash
        );
        repository.saveAndFlush(toEntity(record));
        return record;
    }

    @Override
    public Optional<AuditRecord> findByEventId(String eventId) {
        return repository.findByEventId(eventId).map(this::toDomain);
    }

    @Override
    public boolean seen(String sourceEventId) {
        return repository.existsByEventId(sourceEventId);
    }

    @Override
    public List<AuditRecord> readAllOrdered() {
        return repository.findAllByOrderBySequenceNumberAsc().stream().map(this::toDomain).toList();
    }

    @Override
    public List<AuditRecord> readLineage(String containerId, Instant from, Instant to) {
        return repository.findByContainerIdOrderBySequenceNumberAsc(containerId).stream()
                .filter(entity -> from == null || !entity.getEventTimestamp().isBefore(from))
                .filter(entity -> to == null || !entity.getEventTimestamp().isAfter(to))
                .map(this::toDomain)
                .toList();
    }

    private AuditRecordEntity toEntity(AuditRecord record) {
        return new AuditRecordEntity(
                record.sequenceNumber(),
                record.eventId(),
                record.eventType(),
                record.containerId(),
                record.batchId(),
                record.eventTimestamp(),
                record.payloadJson(),
                record.previousHash(),
                record.hash(),
                Instant.now()
        );
    }

    private AuditRecord toDomain(AuditRecordEntity entity) {
        return new AuditRecord(
                entity.getSequenceNumber(),
                entity.getEventId(),
                entity.getEventType(),
                entity.getContainerId(),
                entity.getBatchId(),
                entity.getEventTimestamp(),
                entity.getPayloadJson(),
                entity.getPreviousHash(),
                entity.getRecordHash()
        );
    }
}
