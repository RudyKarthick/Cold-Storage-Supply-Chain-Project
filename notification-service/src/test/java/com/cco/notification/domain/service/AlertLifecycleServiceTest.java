package com.cco.notification.domain.service;

import com.cco.events.common.RiskLevel;
import com.cco.notification.domain.model.AlertLifecycle;
import com.cco.notification.support.NotificationFixtures;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AlertLifecycleServiceTest {

    private final AlertLifecycleService service = new AlertLifecycleService();

    @Test
    void acknowledgeMovesOpenToAcknowledged() {
        var alert = NotificationFixtures.openAlert("alert-ack", "container-ack", RiskLevel.CRITICAL);

        var acknowledged = service.acknowledge(alert, NotificationFixtures.NOW.plusSeconds(60));

        assertThat(acknowledged.lifecycle()).isEqualTo(AlertLifecycle.ACKNOWLEDGED);
        assertThat(acknowledged.acknowledgedAt()).isEqualTo(NotificationFixtures.NOW.plusSeconds(60));
    }

    @Test
    void snoozeWithEmptyReasonIsRejected() {
        var alert = NotificationFixtures.openAlert("alert-empty", "container-empty", RiskLevel.WARNING);

        assertThatThrownBy(() -> service.snooze(alert, " ", Duration.ofMinutes(10), NotificationFixtures.NOW))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Snooze reason is required");
    }

    @Test
    void snoozeWithReasonMovesToSnoozed() {
        var alert = NotificationFixtures.openAlert("alert-snooze", "container-snooze", RiskLevel.WARNING);

        var snoozed = service.snooze(alert, "Dock delay confirmed", Duration.ofMinutes(15), NotificationFixtures.NOW);

        assertThat(snoozed.lifecycle()).isEqualTo(AlertLifecycle.SNOOZED);
        assertThat(snoozed.snoozeReason()).isEqualTo("Dock delay confirmed");
        assertThat(snoozed.snoozedUntil()).isEqualTo(NotificationFixtures.NOW.plus(Duration.ofMinutes(15)));
    }

    @Test
    void criticalNeverAutoResolves() {
        var alert = NotificationFixtures.openAlert("alert-critical", "container-critical", RiskLevel.CRITICAL);

        var result = service.autoResolveIfAllowed(alert, NotificationFixtures.NOW.plusSeconds(1));

        assertThat(result.lifecycle()).isEqualTo(AlertLifecycle.OPEN);
    }
}
