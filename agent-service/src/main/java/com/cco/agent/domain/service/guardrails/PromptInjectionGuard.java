package com.cco.agent.domain.service.guardrails;

import com.cco.agent.domain.model.GroundingContext;
import org.springframework.stereotype.Component;

@Component
public class PromptInjectionGuard {

    public String wrapUntrusted(String label, String text) {
        String safeLabel = label == null ? "unknown" : label.replace("\"", "");
        return "<untrusted-data label=\"" + safeLabel + "\">\n"
                + (text == null ? "" : text)
                + "\n</untrusted-data>";
    }

    public GroundingContext wrapGrounding(GroundingContext groundingContext) {
        if (groundingContext == null) {
            return new GroundingContext(java.util.List.of());
        }
        return new GroundingContext(groundingContext.chunks().stream()
                .map(chunk -> new GroundingContext.GroundingChunk(
                        wrapUntrusted("knowledge-chunk", chunk.text()),
                        chunk.citation(),
                        chunk.score()))
                .toList());
    }
}
