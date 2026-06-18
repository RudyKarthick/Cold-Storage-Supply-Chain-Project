package com.cco.agent.grounding;

import com.cco.agent.domain.model.GroundingContext;
import com.cco.agent.domain.model.RiskSignal;
import com.cco.agent.domain.port.GroundingPort;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

@Component
public class KnowledgeServiceAdapter implements GroundingPort {

    private final WebClient knowledgeWebClient;
    private final com.cco.agent.config.AgentProperties properties;

    public KnowledgeServiceAdapter(WebClient knowledgeWebClient, com.cco.agent.config.AgentProperties properties) {
        this.knowledgeWebClient = knowledgeWebClient;
        this.properties = properties;
    }

    @Override
    public GroundingContext retrieve(RiskSignal riskSignal) {
        RetrievedChunk[] chunks = knowledgeWebClient.post()
                .uri("/retrieve")
                .bodyValue(Map.of(
                        "query", "container " + riskSignal.containerId() + " risk " + riskSignal.reason(),
                        "topK", 5
                ))
                .retrieve()
                .bodyToMono(RetrievedChunk[].class)
                .block(properties.getExternalCallTimeout());
        if (chunks == null) {
            return new GroundingContext(List.of());
        }
        return new GroundingContext(List.of(chunks).stream()
                .map(chunk -> new GroundingContext.GroundingChunk(chunk.text(), chunk.citation(), chunk.score()))
                .toList());
    }

    record RetrievedChunk(String chunkId, String sourceId, String text, double score, String citation) {
    }
}
