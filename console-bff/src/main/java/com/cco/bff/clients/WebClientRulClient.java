package com.cco.bff.clients;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class WebClientRulClient implements RulClient {

    private final WebClient rulWebClient;
    private final ObjectMapper objectMapper;

    public WebClientRulClient(@Qualifier("rulWebClient") WebClient rulWebClient, ObjectMapper objectMapper) {
        this.rulWebClient = rulWebClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public JsonNode modelHealth() {
        return rulWebClient.get().uri("/model/health")
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();
    }

    @Override
    public JsonNode v3PredictionInfer(JsonNode request) {
        return rulWebClient.post().uri("/v3/predictions/infer")
                .bodyValue(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(JsonNode.class)
                        .defaultIfEmpty(emptyErrorBody())
                        .map(body -> new RulServiceException(response.statusCode(), body)))
                .bodyToMono(JsonNode.class)
                .block();
    }

    private JsonNode emptyErrorBody() {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("error", "rul_service_error");
        body.put("message", "RUL service returned an error without a JSON body.");
        return body;
    }
}
