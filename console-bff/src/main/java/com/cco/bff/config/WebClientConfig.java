package com.cco.bff.config;

import com.cco.common.correlation.CorrelationId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient ontologyWebClient(BffProperties properties) {
        return client(properties.getServices().getOntologyUrl());
    }

    @Bean
    public WebClient riskWebClient(BffProperties properties) {
        return client(properties.getServices().getRiskUrl());
    }

    @Bean
    public WebClient notificationWebClient(BffProperties properties) {
        return client(properties.getServices().getNotificationUrl());
    }

    @Bean
    public WebClient auditWebClient(BffProperties properties) {
        return client(properties.getServices().getAuditUrl());
    }

    @Bean
    public WebClient agentWebClient(BffProperties properties) {
        return client(properties.getServices().getAgentUrl());
    }

    @Bean
    public WebClient rulWebClient(BffProperties properties) {
        return client(properties.getServices().getRulUrl());
    }

    @Bean
    public WebClient knowledgeWebClient(BffProperties properties) {
        return client(properties.getServices().getKnowledgeUrl());
    }

    private WebClient client(String baseUrl) {
        return WebClient.builder()
                .baseUrl(baseUrl)
                .filter(correlationFilter())
                .build();
    }

    private ExchangeFilterFunction correlationFilter() {
        return (request, next) -> {
            String inbound = null;
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                inbound = attrs.getRequest().getHeader(CorrelationId.HEADER);
            }
            String correlationId = CorrelationId.existingOrNew(inbound);
            ClientRequest outbound = ClientRequest.from(request)
                    .header(CorrelationId.HEADER, correlationId)
                    .build();
            return next.exchange(outbound);
        };
    }
}
