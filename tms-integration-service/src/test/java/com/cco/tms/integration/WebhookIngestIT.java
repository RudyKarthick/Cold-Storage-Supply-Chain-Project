package com.cco.tms.integration;

import com.cco.tms.support.ContainersConfig;
import com.cco.tms.support.KafkaTestSupport;
import com.cco.tms.support.TmsFixtures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ContainersConfig.class)
class WebhookIngestIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private KafkaTestSupport kafka;

    @Test
    void acceptsValidWebhookPersistsItAndPublishesInboundEvent() throws Exception {
        try (var consumer = kafka.stringConsumer()) {
            mockMvc.perform(post("/tms/webhook")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "webhookId":"webhook-1",
                                      "containerId":"container-1",
                                      "carrierId":"carrier-1",
                                      "eventType":"SLOT_ACCEPTED",
                                      "payload":{"slot":"08:00"}
                                    }
                                    """))
                    .andExpect(status().isAccepted());

            var matches = kafka.pollValuesContainingForFullDuration(
                    consumer,
                    "tms.webhooks.inbound",
                    "webhook-1",
                    Duration.ofSeconds(8)
            );

            assertThat(matches).hasSize(1);
            assertThat(matches.getFirst())
                    .contains("\"eventType\":\"SLOT_ACCEPTED\"")
                    .contains("\"containerId\":\"container-1\"");
        }
    }

    @Test
    void rejectsMalformedWebhook() throws Exception {
        mockMvc.perform(post("/tms/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "webhookId":"webhook-bad",
                                  "eventType":"SLOT_ACCEPTED"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
}
