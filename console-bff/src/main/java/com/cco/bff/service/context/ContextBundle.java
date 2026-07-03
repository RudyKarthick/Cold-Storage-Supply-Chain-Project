package com.cco.bff.service.context;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ContextBundle(
        CopilotIntent intent,
        ContextSection knowledge,
        ContextSection prediction,
        ContextSection decision,
        ContextSection domain,
        ContextSection digitalTwin,
        ContextSection replay,
        Map<String, String> metadata,
        List<String> missingContext,
        List<String> warnings,
        ContextQuality quality,
        Instant assembledAt
) {
    public ContextBundle {
        if (intent == null) {
            throw new IllegalArgumentException("intent is required");
        }
        if (knowledge == null || prediction == null || decision == null || domain == null || digitalTwin == null || replay == null) {
            throw new IllegalArgumentException("all context sections are required");
        }
        metadata = Map.copyOf(metadata == null ? Map.of() : metadata);
        missingContext = List.copyOf(missingContext == null ? List.of() : missingContext);
        warnings = List.copyOf(warnings == null ? List.of() : warnings);
        if (quality == null) {
            throw new IllegalArgumentException("context quality is required");
        }
        if (assembledAt == null) {
            throw new IllegalArgumentException("assembled timestamp is required");
        }
    }
}
