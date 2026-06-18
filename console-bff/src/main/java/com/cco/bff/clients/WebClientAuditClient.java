package com.cco.bff.clients;

import com.cco.common.time.TimeWindow;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class WebClientAuditClient implements AuditClient {

    private final WebClient auditWebClient;

    public WebClientAuditClient(@Qualifier("auditWebClient") WebClient auditWebClient) {
        this.auditWebClient = auditWebClient;
    }

    @Override
    public JsonNode lineage(String containerId, TimeWindow window) {
        return auditWebClient.get()
                .uri(builder -> {
                    var uri = builder.path("/audit/lineage").queryParam("containerId", containerId);
                    if (window.from() != null) {
                        uri.queryParam("from", window.from());
                    }
                    if (window.to() != null) {
                        uri.queryParam("to", window.to());
                    }
                    return uri.build();
                })
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
    }
}
