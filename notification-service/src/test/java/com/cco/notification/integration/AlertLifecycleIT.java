package com.cco.notification.integration;

import com.cco.events.common.RiskLevel;
import com.cco.notification.domain.model.AlertLifecycle;
import com.cco.notification.persistence.postgres.AlertRepository;
import com.cco.notification.persistence.postgres.PostgresAlertStore;
import com.cco.notification.support.ContainersConfig;
import com.cco.notification.support.NotificationFixtures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ContainersConfig.class)
@Testcontainers
class AlertLifecycleIT {

    @Autowired MockMvc mockMvc;
    @Autowired PostgresAlertStore alertStore;
    @Autowired AlertRepository alertRepository;

    @Test
    void postAckAcknowledgesPersistedOpenAlert() throws Exception {
        var alert = alertStore.saveAlert(NotificationFixtures.openAlert(
                "api-ack-alert", "api-ack-container", RiskLevel.CRITICAL));

        mockMvc.perform(post("/alerts/{alertId}/ack", alert.alertId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lifecycle").value("ACKNOWLEDGED"));

        assertThat(alertRepository.findById(alert.alertId()).orElseThrow().getLifecycle())
                .isEqualTo(AlertLifecycle.ACKNOWLEDGED);
    }

    @Test
    void postSnoozeRequiresReasonAndPersistsSnoozedState() throws Exception {
        var alert = alertStore.saveAlert(NotificationFixtures.openAlert(
                "api-snooze-alert", "api-snooze-container", RiskLevel.WARNING));

        mockMvc.perform(post("/alerts/{alertId}/snooze", alert.alertId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"driver ETA confirmed\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lifecycle").value("SNOOZED"))
                .andExpect(jsonPath("$.snoozeReason").value("driver ETA confirmed"));

        assertThat(alertRepository.findById(alert.alertId()).orElseThrow().getLifecycle())
                .isEqualTo(AlertLifecycle.SNOOZED);

        mockMvc.perform(post("/alerts/{alertId}/snooze", alert.alertId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"\"}"))
                .andExpect(status().isBadRequest());
    }
}
