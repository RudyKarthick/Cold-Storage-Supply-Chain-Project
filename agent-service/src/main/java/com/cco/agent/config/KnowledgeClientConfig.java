package com.cco.agent.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class KnowledgeClientConfig {

    @Bean
    WebClient knowledgeWebClient(AgentProperties properties) {
        return WebClient.builder()
                .baseUrl(properties.getKnowledgeServiceUrl())
                .build();
    }
}
