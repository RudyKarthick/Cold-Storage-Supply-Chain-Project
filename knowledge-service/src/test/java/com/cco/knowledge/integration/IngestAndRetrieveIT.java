package com.cco.knowledge.integration;

import com.cco.knowledge.domain.model.DocumentType;
import com.cco.knowledge.domain.port.VectorStorePort;
import com.cco.knowledge.domain.service.IngestionService;
import com.cco.knowledge.domain.service.RetrievalService;
import com.cco.knowledge.support.ContainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(ContainersConfig.class)
@Testcontainers
class IngestAndRetrieveIT {

    @Autowired IngestionService ingestionService;
    @Autowired RetrievalService retrievalService;
    @Autowired VectorStorePort vectorStorePort;

    @Test
    void ingestRetrieveAndReingestSameDocumentWithoutDuplicateChunks() {
        String text = """
                Fresh salmon must remain cold during transit. Salmon handling requires reefer temperature
                at or below four Celsius. Expedite delivery when salmon thermal exposure persists.
                """;

        var ingest = ingestionService.ingest("salmon-sop-it", DocumentType.SOP, text);
        var firstResults = retrievalService.retrieve("salmon expedite temperature handling", 3);

        assertThat(ingest.chunkCount()).isGreaterThan(0);
        assertThat(firstResults).isNotEmpty();
        assertThat(firstResults.getFirst().chunk().sourceId()).isEqualTo("salmon-sop-it");
        assertThat(firstResults.getFirst().chunk().text()).containsIgnoringCase("salmon");

        long chunkCountAfterFirstIngest = vectorStorePort.countChunksForSource("salmon-sop-it");
        ingestionService.ingest("salmon-sop-it", DocumentType.SOP, text);

        assertThat(vectorStorePort.countChunksForSource("salmon-sop-it"))
                .isEqualTo(chunkCountAfterFirstIngest);
    }
}
