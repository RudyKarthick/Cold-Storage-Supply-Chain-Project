package com.cco.gateway.integration;

import com.cco.gateway.ApiGatewayApplication;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.filter.ratelimit.AbstractRateLimiter;
import org.springframework.cloud.gateway.filter.ratelimit.RateLimiter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = ApiGatewayApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@Import(GatewayRoutingIT.TestGatewaySupport.class)
class GatewayRoutingIT {

    @Test
    void actuatorHealthIsPublic() {
        webTestClient.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void unauthenticatedApiRequestIsRejected() {
        webTestClient.get()
                .uri("/api/ontology/containers")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void authenticatedRequestIsRoutedAndReceivesCorrelationId() {
        webTestClient
                .mutateWith(SecurityMockServerConfigurers.mockJwt().jwt(jwt -> jwt.subject("operator-1")))
                .get()
                .uri("/api/ontology/containers")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().exists("X-Correlation-ID")
                .expectBody(String.class)
                .value(body -> assertThat(body).isEqualTo("ontology-ok"));
    }

    @Test
    void existingCorrelationIdIsForwarded() {
        webTestClient
                .mutateWith(SecurityMockServerConfigurers.mockJwt().jwt(jwt -> jwt.subject("operator-1")))
                .get()
                .uri("/api/devices/container-1")
                .header("X-Correlation-ID", "corr-existing")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Correlation-ID", "corr-existing")
                .expectBody(String.class)
                .value(body -> assertThat(body).isEqualTo("devices-ok"));
    }

    @Test
    void rateLimitExceededReturnsTooManyRequests() {
        webTestClient
                .mutateWith(SecurityMockServerConfigurers.mockJwt().jwt(jwt -> jwt.subject("operator-2")))
                .get()
                .uri("/api/bff/fleet")
                .exchange()
                .expectStatus().isEqualTo(429);
    }

    @Autowired
    private WebTestClient webTestClient;

    static class TestGatewaySupport {

        @Bean
        @Primary
        RateLimiter<?> denyRateLimiter() {
            return new DenyRateLimiter();
        }

        @Bean
        DownstreamController downstreamController() {
            return new DownstreamController();
        }

        @RestController
        static class DownstreamController {

            @GetMapping("/downstream/ontology")
            Mono<String> ontology() {
                return Mono.just("ontology-ok");
            }

            @GetMapping("/downstream/devices")
            Mono<String> devices() {
                return Mono.just("devices-ok");
            }

            @GetMapping("/downstream/bff")
            Mono<String> bff() {
                return Mono.just("bff-ok");
            }
        }
    }

    static final class DenyRateLimiter extends AbstractRateLimiter<DenyRateLimiter.Config> {

        DenyRateLimiter() {
            super(Config.class, "deny-rate-limiter", null);
        }

        @Override
        public Mono<Response> isAllowed(String routeId, String id) {
            return Mono.just(new Response(false, Map.of("X-RateLimit-Remaining", "0")));
        }

        @Override
        public Map<String, Config> getConfig() {
            return Map.of();
        }

        static class Config {
        }
    }
}
