package com.cco.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import java.util.List;
import java.util.UUID;

@Component
class CorrelationIdGatewayFilterFactory
        extends AbstractGatewayFilterFactory<CorrelationIdGatewayFilterFactory.Config> {

    private static final String HEADER_NAME = "X-Correlation-ID";

    CorrelationIdGatewayFilterFactory() {
        super(Config.class);
    }

    @Override
    public String name() {
        return "CorrelationId";
    }

    @Override
    public GatewayFilter apply(Config config) {
        return new CorrelationIdFilter().apply();
    }

    static class Config {
    }
}

public class CorrelationIdFilter {

    public static final String HEADER_NAME = "X-Correlation-ID";

    public GatewayFilter apply() {
        return (exchange, chain) -> {
            String correlationId = firstHeader(exchange, HEADER_NAME);
            if (correlationId == null || correlationId.isBlank()) {
                correlationId = UUID.randomUUID().toString();
            }
            String resolvedCorrelationId = correlationId;

            ServerHttpRequest request = exchange.getRequest()
                    .mutate()
                    .headers(headers -> headers.set(HEADER_NAME, resolvedCorrelationId))
                    .build();
            ServerWebExchange mutated = exchange.mutate().request(request).build();
            mutated.getResponse().getHeaders().set(HEADER_NAME, resolvedCorrelationId);
            return chain.filter(mutated);
        };
    }

    private String firstHeader(ServerWebExchange exchange, String headerName) {
        List<String> values = exchange.getRequest().getHeaders().get(headerName);
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.getFirst();
    }
}
