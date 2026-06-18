package com.cco.tms.integration;

import com.cco.tms.support.ContainersConfig;
import com.cco.tms.support.KafkaTestSupport;
import com.cco.tms.support.TmsFixtures;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.Duration;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(ContainersConfig.class)
class ExpediteFlowIT {

    private static final WireMockServer WIRE_MOCK = new WireMockServer(options().dynamicPort());

    static {
        WIRE_MOCK.start();
    }

    @Autowired
    private KafkaTestSupport kafka;

    @DynamicPropertySource
    static void dynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("cco.tms.base-url", WIRE_MOCK::baseUrl);
    }

    @BeforeEach
    void resetWireMock() {
        WIRE_MOCK.resetAll();
        WIRE_MOCK.stubFor(com.github.tomakehurst.wiremock.client.WireMock.post(
                        urlEqualTo("/api/v1/shipments/container-1/priority"))
                .withHeader("Authorization", equalTo("Bearer local-expedite-token"))
                .withRequestBody(equalToJson("{\"priority\":2,\"actionId\":\"act-idem-expedite\"}"))
                .willReturn(okJson("{\"reference\":\"tms-ref-1\"}")));
    }

    @AfterAll
    static void stopWireMock() {
        WIRE_MOCK.stop();
    }

    @Test
    void executesValidExpediteAndDeduplicatesByIdempotencyKey() throws Exception {
        try (var consumer = kafka.stringConsumer()) {
            kafka.send("agent.actions.proposed", "container-1", TmsFixtures.expediteAction("idem-expedite"));
            kafka.send("agent.actions.proposed", "container-1", TmsFixtures.expediteAction("idem-expedite"));

            var matches = kafka.pollValuesContainingForFullDuration(
                    consumer,
                    "tms.actions.executed",
                    "idem-expedite",
                    Duration.ofSeconds(8)
            );

            assertThat(matches).hasSize(1);
            assertThat(matches.getFirst())
                    .contains("\"status\":\"EXECUTED\"")
                    .contains("\"tmsReference\":\"tms-ref-1\"");
            WIRE_MOCK.verify(1, postRequestedFor(urlEqualTo("/api/v1/shipments/container-1/priority")));
        }
    }
}
