package com.cco.knowledge.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class OllamaConfig {

    @Bean
    RestClient ollamaRestClient(KnowledgeProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.getOllamaBaseUrl())
                .build();
    }
}
