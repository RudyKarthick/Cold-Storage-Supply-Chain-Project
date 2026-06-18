package com.cco.knowledge.inference;

import com.cco.knowledge.config.KnowledgeProperties;
import com.cco.knowledge.domain.port.ChatPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
@Profile("!test")
public class OllamaChatAdapter implements ChatPort {

    private final RestClient restClient;
    private final KnowledgeProperties properties;

    public OllamaChatAdapter(RestClient ollamaRestClient, KnowledgeProperties properties) {
        this.restClient = ollamaRestClient;
        this.properties = properties;
    }

    @Override
    public String complete(String prompt) {
        Map<?, ?> response = restClient.post()
                .uri("/api/generate")
                .body(Map.of("model", properties.getChatModel(), "prompt", prompt, "stream", false))
                .retrieve()
                .body(Map.class);
        Object value = response == null ? null : response.get("response");
        if (!(value instanceof String answer)) {
            throw new IllegalStateException("Ollama chat response did not contain text");
        }
        return answer;
    }
}
