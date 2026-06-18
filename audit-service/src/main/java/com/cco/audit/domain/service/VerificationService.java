package com.cco.audit.domain.service;

import com.cco.audit.config.AuditProperties;
import com.cco.audit.domain.model.AuditRecord;
import com.cco.audit.domain.model.ChainVerificationResult;
import com.cco.audit.domain.port.AuditStorePort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VerificationService {

    private final AuditStorePort store;
    private final HashChain hashChain;
    private final AuditProperties properties;

    public VerificationService(AuditStorePort store, HashChain hashChain, AuditProperties properties) {
        this.store = store;
        this.hashChain = hashChain;
        this.properties = properties;
    }

    public ChainVerificationResult verify() {
        List<AuditRecord> records = store.readAllOrdered();
        String previousHash = properties.getGenesisHash();
        long expectedSequence = 1L;
        for (AuditRecord record : records) {
            if (record.sequenceNumber() != expectedSequence) {
                return ChainVerificationResult.brokenAt(record.sequenceNumber());
            }
            if (!previousHash.equals(record.previousHash())) {
                return ChainVerificationResult.brokenAt(record.sequenceNumber());
            }
            String expectedHash = hashChain.computeHash(
                    record.previousHash(),
                    record.payloadJson(),
                    record.sequenceNumber(),
                    record.eventTimestamp()
            );
            if (!expectedHash.equals(record.hash())) {
                return ChainVerificationResult.brokenAt(record.sequenceNumber());
            }
            previousHash = record.hash();
            expectedSequence++;
        }
        return ChainVerificationResult.ok();
    }
}
