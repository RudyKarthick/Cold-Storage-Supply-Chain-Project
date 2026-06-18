package com.cco.audit.domain.service;

import com.cco.audit.domain.model.AuditEventType;
import com.cco.audit.domain.model.AuditRecord;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

public class HashChain {

    public String computeHash(String previousHash, String canonicalPayload, long sequenceNumber, Instant timestamp) {
        String material = previousHash + canonicalPayload + sequenceNumber + timestamp;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(material.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }

    public AuditRecord link(long sequenceNumber,
                            String eventId,
                            AuditEventType eventType,
                            String containerId,
                            String batchId,
                            Instant timestamp,
                            String canonicalPayload,
                            String previousHash) {
        return new AuditRecord(
                sequenceNumber,
                eventId,
                eventType,
                containerId,
                batchId,
                timestamp,
                canonicalPayload,
                previousHash,
                computeHash(previousHash, canonicalPayload, sequenceNumber, timestamp)
        );
    }
}
