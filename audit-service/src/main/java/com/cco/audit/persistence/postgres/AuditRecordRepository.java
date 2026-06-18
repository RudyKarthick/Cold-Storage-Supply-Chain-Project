package com.cco.audit.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AuditRecordRepository extends JpaRepository<AuditRecordEntity, Long> {

    Optional<AuditRecordEntity> findByEventId(String eventId);

    boolean existsByEventId(String eventId);

    Optional<AuditRecordEntity> findTopByOrderBySequenceNumberDesc();

    List<AuditRecordEntity> findAllByOrderBySequenceNumberAsc();

    List<AuditRecordEntity> findByContainerIdOrderBySequenceNumberAsc(String containerId);
}
