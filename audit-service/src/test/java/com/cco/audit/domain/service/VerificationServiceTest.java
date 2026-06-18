package com.cco.audit.domain.service;

import com.cco.audit.config.AuditProperties;
import com.cco.audit.domain.model.AuditEventType;
import com.cco.audit.domain.model.AuditRecord;
import com.cco.audit.domain.port.AuditStorePort;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class VerificationServiceTest {

    private final HashChain hashChain = new HashChain();
    private final AuditProperties properties = new AuditProperties();

    @Test
    void intactChainVerifies() {
        List<AuditRecord> chain = chain();
        VerificationService service = new VerificationService(new InMemoryStore(chain), hashChain, properties);

        assertThat(service.verify().intact()).isTrue();
        assertThat(service.verify().firstBrokenSequence()).isNull();
    }

    @Test
    void alteredRecordPayloadIsDetectedAtExactSequence() {
        List<AuditRecord> chain = new ArrayList<>(chain());
        AuditRecord second = chain.get(1);
        chain.set(1, new AuditRecord(
                second.sequenceNumber(),
                second.eventId(),
                second.eventType(),
                second.containerId(),
                second.batchId(),
                second.eventTimestamp(),
                "{\"tampered\":true}",
                second.previousHash(),
                second.hash()
        ));
        VerificationService service = new VerificationService(new InMemoryStore(chain), hashChain, properties);

        assertThat(service.verify().intact()).isFalse();
        assertThat(service.verify().firstBrokenSequence()).isEqualTo(2L);
    }

    @Test
    void sequenceReorderingIsDetectedAtExactSequence() {
        List<AuditRecord> chain = new ArrayList<>(chain());
        chain.set(1, chain.get(2));
        chain.set(2, chain().get(1));
        VerificationService service = new VerificationService(new InMemoryStore(chain), hashChain, properties);

        assertThat(service.verify().intact()).isFalse();
        assertThat(service.verify().firstBrokenSequence()).isEqualTo(3L);
    }

    private List<AuditRecord> chain() {
        Instant base = Instant.parse("2026-06-10T00:00:00Z");
        AuditRecord first = hashChain.link(1, "event-1", AuditEventType.RISK_STATE,
                "CONT-1", null, base, "{\"event\":1}", properties.getGenesisHash());
        AuditRecord second = hashChain.link(2, "event-2", AuditEventType.AGENT_DECISION,
                "CONT-1", null, base.plusSeconds(1), "{\"event\":2}", first.hash());
        AuditRecord third = hashChain.link(3, "event-3", AuditEventType.TMS_ACTION,
                "CONT-1", null, base.plusSeconds(2), "{\"event\":3}", second.hash());
        return List.of(first, second, third);
    }

    private static class InMemoryStore implements AuditStorePort {
        private final List<AuditRecord> records;

        InMemoryStore(List<AuditRecord> records) {
            this.records = records;
        }

        @Override
        public AuditRecord append(String eventId, AuditEventType eventType, String containerId, String batchId,
                                  Instant eventTimestamp, String payloadJson, String genesisHash) {
            throw new UnsupportedOperationException("test store is read-only");
        }

        @Override
        public Optional<AuditRecord> findByEventId(String eventId) {
            return records.stream().filter(record -> record.eventId().equals(eventId)).findFirst();
        }

        @Override
        public List<AuditRecord> readAllOrdered() {
            return records;
        }

        @Override
        public List<AuditRecord> readLineage(String containerId, Instant from, Instant to) {
            return records.stream().filter(record -> containerId.equals(record.containerId())).toList();
        }
    }
}
