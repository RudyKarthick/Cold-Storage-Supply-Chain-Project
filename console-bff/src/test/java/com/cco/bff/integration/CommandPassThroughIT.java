package com.cco.bff.integration;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class CommandPassThroughIT {

    private static final WireMockServer WIREMOCK = new WireMockServer(0);

    static {
        WIREMOCK.start();
    }

    @Autowired TestRestTemplate restTemplate;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        String baseUrl = WIREMOCK.baseUrl();
        registry.add("cco.bff.services.notification-url", () -> baseUrl);
        registry.add("cco.bff.services.agent-url", () -> baseUrl);
    }

    @BeforeEach
    void reset() {
        WIREMOCK.resetAll();
    }

    @AfterAll
    static void stop() {
        WIREMOCK.stop();
    }

    @Test
    void alertAckAndSnoozeAreForwardedToNotificationService() {
        WIREMOCK.stubFor(post(urlEqualTo("/alerts/alert-1/ack"))
                .willReturn(okJson("{\"alertId\":\"alert-1\",\"containerId\":\"CONT-1\",\"severity\":\"CRITICAL\",\"lifecycle\":\"ACKNOWLEDGED\",\"reason\":\"risk\",\"createdAt\":\"2026-06-10T12:00:00Z\"}")));
        WIREMOCK.stubFor(post(urlEqualTo("/alerts/alert-1/snooze"))
                .withRequestBody(equalToJson("{\"reason\":\"dock delay\"}"))
                .willReturn(okJson("{\"alertId\":\"alert-1\",\"containerId\":\"CONT-1\",\"severity\":\"CRITICAL\",\"lifecycle\":\"SNOOZED\",\"reason\":\"risk\",\"createdAt\":\"2026-06-10T12:00:00Z\"}")));

        String ack = restTemplate.postForObject("/api/bff/alerts/alert-1/ack", null, String.class);
        String snooze = restTemplate.postForObject("/api/bff/alerts/alert-1/snooze",
                json("{\"reason\":\"dock delay\"}"), String.class);

        assertThat(ack).contains("\"lifecycle\":\"ACKNOWLEDGED\"");
        assertThat(snooze).contains("\"lifecycle\":\"SNOOZED\"");
        WIREMOCK.verify(postRequestedFor(urlEqualTo("/alerts/alert-1/ack")));
        WIREMOCK.verify(postRequestedFor(urlEqualTo("/alerts/alert-1/snooze")));
    }

    @Test
    void killSwitchAndApprovalsAreForwardedToAgentService() {
        WIREMOCK.stubFor(post(urlEqualTo("/agent/kill-switch"))
                .withRequestBody(equalToJson("{\"enabled\":false}"))
                .willReturn(okJson("{\"enabled\":false}")));
        WIREMOCK.stubFor(post(urlEqualTo("/agent/approvals/decision-1/approve"))
                .willReturn(okJson("{\"decisionId\":\"decision-1\",\"updated\":true}")));
        WIREMOCK.stubFor(post(urlEqualTo("/agent/approvals/decision-2/reject"))
                .willReturn(okJson("{\"decisionId\":\"decision-2\",\"updated\":true}")));

        String kill = restTemplate.postForObject("/api/bff/agent/kill-switch",
                json("{\"enabled\":false}"), String.class);
        String approve = restTemplate.postForObject("/api/bff/agent/approvals/decision-1/approve", null, String.class);
        String reject = restTemplate.postForObject("/api/bff/agent/approvals/decision-2/reject", null, String.class);

        assertThat(kill).contains("\"enabled\":false");
        assertThat(approve).contains("\"decisionId\":\"decision-1\"");
        assertThat(reject).contains("\"decisionId\":\"decision-2\"");
        WIREMOCK.verify(postRequestedFor(urlEqualTo("/agent/kill-switch")));
        WIREMOCK.verify(postRequestedFor(urlEqualTo("/agent/approvals/decision-1/approve")));
        WIREMOCK.verify(postRequestedFor(urlEqualTo("/agent/approvals/decision-2/reject")));
    }

    @Test
    void agentDecisionsQueryIsForwardedToAgentService() {
        WIREMOCK.stubFor(get(urlPathEqualTo("/agent/decisions"))
                .withQueryParam("containerId", equalTo("container-1"))
                .withQueryParam("outcome", equalTo("PROPOSE"))
                .withQueryParam("page", equalTo("0"))
                .withQueryParam("size", equalTo("10"))
                .willReturn(okJson("""
                        {"items":[{"decisionId":"decision-1","containerId":"container-1","outcome":"PROPOSE"}],"page":0,"size":10,"totalItems":1,"totalPages":1}
                        """)));

        String body = restTemplate.getForObject(
                "/api/bff/agent/decisions?containerId=container-1&outcome=PROPOSE&page=0&size=10",
                String.class);

        assertThat(body).contains("\"decisionId\":\"decision-1\"");
        WIREMOCK.verify(getRequestedFor(urlPathEqualTo("/agent/decisions"))
                .withQueryParam("containerId", equalTo("container-1"))
                .withQueryParam("outcome", equalTo("PROPOSE"))
                .withQueryParam("page", equalTo("0"))
                .withQueryParam("size", equalTo("10")));
    }

    private HttpEntity<String> json(String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }
}
