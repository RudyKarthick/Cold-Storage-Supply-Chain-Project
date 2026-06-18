package com.cco.knowledge.api.dto;

import java.util.List;

public record CopilotAnswer(
        String answer,
        List<RetrievedChunk> citedChunks
) {
}
