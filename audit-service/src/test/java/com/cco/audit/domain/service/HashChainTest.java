package com.cco.audit.domain.service;

import com.cco.audit.config.CanonicalJsonConfig;
import com.cco.audit.domain.model.AuditEventType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class HashChainTest {

    private final ObjectMapper canonicalMapper = new CanonicalJsonConfig().canonicalObjectMapper();
    private final HashChain hashChain = new HashChain();

    @Test
    void canonicalPayloadProducesDeterministicHashRegardlessOfInputOrder() throws Exception {
        Map<String, Object> first = new LinkedHashMap<>();
        first.put("containerId", "CONT-1");
        first.put("risk", "CRITICAL");
        first.put("decisionId", "decision-1");

        Map<String, Object> second = new LinkedHashMap<>();
        second.put("decisionId", "decision-1");
        second.put("risk", "CRITICAL");
        second.put("containerId", "CONT-1");

        String firstJson = canonicalMapper.writeValueAsString(first);
        String secondJson = canonicalMapper.writeValueAsString(second);

        assertThat(firstJson).isEqualTo(secondJson);
        assertThat(hashChain.computeHash("genesis", firstJson, 1, Instant.parse("2026-06-10T00:00:00Z")))
                .isEqualTo(hashChain.computeHash("genesis", secondJson, 1, Instant.parse("2026-06-10T00:00:00Z")));
    }

    @Test
    void changedPayloadChangesHashAndGenesisLinksFirstRecord() throws Exception {
        Instant timestamp = Instant.parse("2026-06-10T00:00:00Z");
        String safe = canonicalMapper.writeValueAsString(Map.of("containerId", "CONT-1", "risk", "SAFE"));
        String critical = canonicalMapper.writeValueAsString(Map.of("containerId", "CONT-1", "risk", "CRITICAL"));

        var first = hashChain.link(1, "event-1", AuditEventType.RISK_STATE,
                "CONT-1", null, timestamp, safe, "genesis");

        assertThat(first.previousHash()).isEqualTo("genesis");
        assertThat(first.hash()).isEqualTo(hashChain.computeHash("genesis", safe, 1, timestamp));
        assertThat(hashChain.computeHash("genesis", critical, 1, timestamp)).isNotEqualTo(first.hash());
    }
}
