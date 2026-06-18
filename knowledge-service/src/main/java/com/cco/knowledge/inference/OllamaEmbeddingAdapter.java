package com.cco.knowledge.inference;

import com.cco.knowledge.config.KnowledgeProperties;
import com.cco.knowledge.domain.port.EmbeddingPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
@Profile("!test")
public class OllamaEmbeddingAdapter implements EmbeddingPort {

    private final RestClient restClient;
    private final KnowledgeProperties properties;

    public OllamaEmbeddingAdapter(RestClient ollamaRestClient, KnowledgeProperties properties) {
        this.restClient = ollamaRestClient;
        this.properties = properties;
    }

    @Override
    public double[] embed(String text) {
        Map<?, ?> response = restClient.post()
                .uri("/api/embeddings")
                .body(Map.of("model", properties.getEmbeddingModel(), "prompt", text))
                .retrieve()
                .body(Map.class);
        Object value = response == null ? null : response.get("embedding");
        if (!(value instanceof List<?> values)) {
            throw new IllegalStateException("Ollama embedding response did not contain an embedding");
        }
        double[] embedding = new double[values.size()];
        for (int i = 0; i < values.size(); i++) {
            embedding[i] = ((Number) values.get(i)).doubleValue();
        }
        return embedding;
    }
}
