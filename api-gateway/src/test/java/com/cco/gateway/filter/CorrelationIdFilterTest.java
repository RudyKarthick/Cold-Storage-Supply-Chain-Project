package com.cco.gateway.filter;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    void generatesCorrelationIdWhenAbsent() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/ontology/containers"));
        AtomicReference<ServerWebExchange> captured = new AtomicReference<>();

        filter.apply().filter(exchange, next -> {
            captured.set(next);
            return Mono.empty();
        }).block();

        String generated = captured.get().getRequest().getHeaders().getFirst(CorrelationIdFilter.HEADER_NAME);
        assertThat(generated).isNotBlank();
        assertThat(exchange.getResponse().getHeaders().getFirst(CorrelationIdFilter.HEADER_NAME)).isEqualTo(generated);
    }

    @Test
    void forwardsExistingCorrelationId() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest
                .get("/api/ontology/containers")
                .header(CorrelationIdFilter.HEADER_NAME, "corr-123"));
        AtomicReference<ServerWebExchange> captured = new AtomicReference<>();

        filter.apply().filter(exchange, next -> {
            captured.set(next);
            return Mono.empty();
        }).block();

        assertThat(captured.get().getRequest().getHeaders().getFirst(CorrelationIdFilter.HEADER_NAME))
                .isEqualTo("corr-123");
        assertThat(exchange.getResponse().getHeaders().getFirst(CorrelationIdFilter.HEADER_NAME))
                .isEqualTo("corr-123");
    }
}
