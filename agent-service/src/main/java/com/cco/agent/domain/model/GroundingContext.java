package com.cco.agent.domain.model;

import java.util.List;

public record GroundingContext(List<GroundingChunk> chunks) {

    public GroundingContext {
        chunks = chunks == null ? List.of() : List.copyOf(chunks);
    }

    public record GroundingChunk(String text, String citation, double score) {
    }
}
