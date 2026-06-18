package com.cco.tms.integration;

import com.cco.tms.support.ContainersConfig;
import com.cco.tms.support.KafkaTestSupport;
import com.cco.tms.support.TmsFixtures;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(ContainersConfig.class)
class RejectedActionIT {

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

    @AfterAll
    static void stopWireMock() {
        WIRE_MOCK.stop();
    }

    @Test
    void rejectsDisallowedActionWithoutCallingCarrierTms() throws Exception {
        try (var consumer = kafka.stringConsumer()) {
            kafka.send("agent.actions.proposed", "container-1", TmsFixtures.cancelAction("idem-reject"));

            var matches = kafka.pollValuesContainingForFullDuration(
                    consumer,
                    "tms.actions.executed",
                    "idem-reject",
                    Duration.ofSeconds(8)
            );

            assertThat(matches).hasSize(1);
            assertThat(matches.getFirst())
                    .contains("\"status\":\"REJECTED\"")
                    .contains("not allowlisted");
            WIRE_MOCK.verify(0, postRequestedFor(urlMatching(".*")));
        }
    }
}
