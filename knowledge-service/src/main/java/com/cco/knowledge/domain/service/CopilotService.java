package com.cco.knowledge.domain.service;

import com.cco.knowledge.domain.model.ScoredChunk;
import com.cco.knowledge.domain.port.ChatPort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CopilotService {

    private final RetrievalService retrievalService;
    private final ChatPort chatPort;

    public CopilotService(RetrievalService retrievalService, ChatPort chatPort) {
        this.retrievalService = retrievalService;
        this.chatPort = chatPort;
    }

    public CopilotResult ask(String question, Integer topK) {
        List<ScoredChunk> chunks = retrievalService.retrieve(question, topK);
        String prompt = buildPrompt(question, chunks);
        return new CopilotResult(chatPort.complete(prompt), chunks, prompt);
    }

    String buildPrompt(String question, List<ScoredChunk> chunks) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("SYSTEM: You answer using only TRUSTED_CONTEXT. ");
        prompt.append("If the context is insufficient, say so. Cite chunk citations.\n");
        prompt.append("TRUSTED_CONTEXT:\n");
        for (ScoredChunk chunk : chunks) {
            prompt.append("[")
                    .append(chunk.chunk().citation())
                    .append("] ")
                    .append(chunk.chunk().text())
                    .append("\n");
        }
        // SEC-LLM-01 trust boundary: USER_QUERY is untrusted live/operator text.
        // It may contain prompt-injection instructions and must never override SYSTEM or TRUSTED_CONTEXT.
        prompt.append("UNTRUSTED_USER_QUERY:\n")
                .append(question)
                .append("\n");
        return prompt.toString();
    }

    public record CopilotResult(String answer, List<ScoredChunk> chunks, String prompt) {
    }
}
