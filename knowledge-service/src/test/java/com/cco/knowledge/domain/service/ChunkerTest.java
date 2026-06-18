package com.cco.knowledge.domain.service;

import com.cco.knowledge.domain.model.Document;
import com.cco.knowledge.domain.model.DocumentType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ChunkerTest {

    @Test
    void chunksDeterministicallyWithOverlapAndStableIds() {
        Chunker chunker = new Chunker(5, 2);
        Document document = new Document("doc-1", "sop-1", DocumentType.SOP, "hash",
                "one two three four five six seven eight nine");

        var first = chunker.chunk(document);
        var second = chunker.chunk(document);

        assertThat(first).hasSize(3);
        assertThat(first.get(0).text()).isEqualTo("one two three four five");
        assertThat(first.get(1).text()).isEqualTo("four five six seven eight");
        assertThat(first.get(2).text()).isEqualTo("seven eight nine");
        assertThat(first).extracting("chunkId").containsExactlyElementsOf(
                second.stream().map(chunk -> chunk.chunkId()).toList());
        assertThat(first.get(0).citation()).isEqualTo("sop-1#chunk-0");
    }
}
