package com.cco.notification.domain.service;

import com.cco.events.common.RiskLevel;
import com.cco.events.risk.RiskStateTransition;
import com.cco.notification.support.NotificationFixtures;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationRouterTest {

    private final NotificationRouter router = new NotificationRouter();

    @Test
    void riskSafeToCriticalRoutesToBothPlanes() {
        var transition = NotificationFixtures.transition("transition-critical", "container-1",
                RiskLevel.SAFE, RiskLevel.CRITICAL);

        var decision = router.routeRiskTransition(transition, false);

        assertThat(decision.coldChainAlerts()).hasSize(1);
        assertThat(decision.coldChainAlerts().getFirst().containerId()).isEqualTo("container-1");
        assertThat(decision.coldChainAlerts().getFirst().severity()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(decision.carrierNotifications()).hasSize(1);
        assertThat(decision.carrierNotifications().getFirst().action()).isEqualTo("EXPEDITE_REQUIRED");
    }

    @Test
    void riskSafeToWarningRoutesToDispatchPlaneOnly() {
        var transition = NotificationFixtures.transition("transition-warning", "container-2",
                RiskLevel.SAFE, RiskLevel.WARNING);

        var decision = router.routeRiskTransition(transition, false);

        assertThat(decision.coldChainAlerts()).hasSize(1);
        assertThat(decision.coldChainAlerts().getFirst().severity()).isEqualTo(RiskLevel.WARNING);
        assertThat(decision.carrierNotifications()).isEmpty();
    }

    @Test
    void criticalToCriticalNoChangeRoutesToNothing() {
        RiskStateTransition transition = NotificationFixtures.transition("transition-noop", "container-3",
                RiskLevel.CRITICAL, RiskLevel.CRITICAL);

        assertThat(router.routeRiskTransition(transition, false).isEmpty()).isTrue();
    }

    @Test
    void duplicateTransitionIdRoutesToNoNotification() {
        var transition = NotificationFixtures.transition("transition-duplicate", "container-4",
                RiskLevel.SAFE, RiskLevel.CRITICAL);

        assertThat(router.routeRiskTransition(transition, true).isEmpty()).isTrue();
    }

    @Test
    void telemetryLostDeviceAlertRoutesToDispatchImmediately() {
        var alert = NotificationFixtures.telemetryLost("lost-alert-1", "container-5");

        var decision = router.routeDeviceAlert(alert, false);

        assertThat(decision.coldChainAlerts()).hasSize(1);
        assertThat(decision.coldChainAlerts().getFirst().sourceEventId()).isEqualTo("lost-alert-1");
        assertThat(decision.coldChainAlerts().getFirst().severity()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(decision.carrierNotifications()).isEmpty();
    }
}
